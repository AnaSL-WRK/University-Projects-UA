#!/bin/bash


print_header() {
  current_date=$(date +%Y%m%d)
  toPrint="SIZE NAME $current_date"

  for arg in "$@"; do
    toPrint+=" $arg"
  done

  echo "$toPrint"
}

calculate_space() {
calculate_directory_size() {
  directory=$1

  command="find "$directory" -type f 2>/dev/null"

  # Append conditions to the find command based on the options provided
  [ -n "$regex" ] && command+=" -name $regex"
  [ -n "$max_date" ] && command+=" -not -newermt "$max_date""
  [ -n "$min_size" ] && command+=" -size $min_size"

  # Find all files, including those in subdirectories, sum their sizes with stat
  total_size=$(eval $command -exec stat --format=%s {} + 2>/dev/null | awk '{total += $1} END {print total}')
  echo $total_size
}

get_space_info() {
    for dir in "$@"; do
        # Use find to get all directories, including subdirectories
        while IFS= read -r -d '' subdir; do
            if [ -r "$subdir" ]; then
                size=$(calculate_directory_size "$subdir")
                if [ -z "$size" ]; then
                    size=0
                fi
                echo "$size $subdir"
            else
                echo "NA $subdir"
            fi
        done < <(find "$dir" -type d -print0  2>/dev/null)
    done
}
        

   for directory in "$@"; do
    #check if the directory exists
    if [ -d "$directory" ]
    then
      if [ -r "$directory" ]
      then
    
        
        if [ -n "$limit" ]
        then

          if [ -n "$sort_option" ] && [ "$sort_option" = "-r" ]
          then
                # Sort by size with limit
                get_space_info "$@" | sort -n | head -n "$limit"
        

          elif [ -n "$sort_option" ] && [ "$sort_option" = "-a" ]   
          then
            # Sort by name with limit
            get_space_info "$@" | sort --k 2 | head -n "$limit"

          else
              # default with limit
              get_space_info "$@" | sort -nr | head -n "$limit"
          fi



        elif  [ -n "$sort_option" ]
        then
          if [ "$sort_option" = "-r" ]
          then
            # Sort by size in reverse order
              get_space_info "$@" | sort -n
        

          elif [ "$sort_option" = "-a" ]
              then
                get_space_info "$@" | sort --k 2
                
            else
              #default
              get_space_info "$@" | sort -nr -k1 
                
            fi
      else  
        #default
        get_space_info "$@" | sort -nr
      fi

  else
          echo "You do not have read permissions for the directory: $directory"
    fi

  else
      echo "Directory doesn't exist or is invalid: $directory"
  fi
  done
}

# Processar argumentos de linha de comando
while getopts "n:d:s:ral:" opt; do
  case $opt in
    n)
      regex=\"$OPTARG\"
      ;;
    d)
      max_date=$(date -d "$OPTARG" "+%Y-%m-%dT%H:%M:%S")
      ;;
    s)
      min_size="+$OPTARG"c
      ;;
    l)
      limit="$OPTARG"
      ;;
    r)
      sort_option="-r"
      ;;
    a)
      sort_option="-a"
      ;;
      
    *)
      echo "Opção inválida: -$OPTARG" >&2
      exit 1
      ;;
  esac
done



directory="${!#}"

print_header "$@"
shift $((OPTIND-1))
calculate_space "$@"
