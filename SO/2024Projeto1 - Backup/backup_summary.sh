#!/bin/bash

first_run=false
check_flag=false
tfile=""
regexpr=""
shopt -s dotglob  #include hidden files in globbing pattern



validate_entries() {

    if [ $# -lt 2 ] || [ $# -gt 5 ] ; then         #min: dir1, backup ; max: dir1, backup, -c , -b, -r
        echo "Usage: $0 [-c] [-b tfile] [-r regexpr] dir_trabalho dir_backup"
        exit 1
    fi


    while getopts "cb:r:" opt; do                   #validate options (-c, -b, -r)
        case "$opt" in
            c)
                check_flag=true
                ;;

            b)
                tfile=$OPTARG
                ;;

            r)
                regexpr=$OPTARG
                ;;

            *)
                echo "Usage: $0 [-c] [-b tfile] [-r regexpr] dir_trabalho dir_backup"
                exit 1
                ;;
        esac
    done
    shift $((OPTIND-1))


    src_dir="$1"
    dest_dir="$2"


    if [ ! -d "$1" ]; then                            #dir1 has to exist and be a directory
        echo ""$1" does not exist or is not a directory. Please provide a valid directory to backup."
        exit 1
    fi


    if [ ! -e "$2" ]; then                            #if backup doesnt exist, create it
        echo "mkdir -p "$2""

        if [ $check_flag == false ]; then
                mkdir -p "$2" 2>/dev/null               #suppress error message

                if [ $? -ne 0 ]; then                  #if failed to create, exit
                    echo "ERROR: Failed to create directory "$2". Permission denied or invalid path."
                    exit 1
                fi  

                first_run=true                         
        fi   
      
    elif [ ! -d "$2" ]; then                          #if backup is not a directory, exit
            echo ""$2" is not a directory. Please provide a valid directory to backup."
            exit 1

    elif [ ! "$(ls -A "$2")" ]; then                  #if backup is empty, set first_run flag
        first_run=true
    fi
}

first_run_script() {

    local dir1="$1"
    local backup_dir="$2"

    #initialize counts locally for this directory
    local errors=0
    local warnings=0
    local copied=0
    local copied_size=0


    
    for file_path in "$dir1"/*; do

        file=$(basename "$file_path")

        if [ -f "$dir1/$file" ]; then 
            echo "cp -a "$dir1/$file $backup_dir""

            if [ $check_flag == false ]; then
                cp -a "$dir1/$file" "$backup_dir" 2>/dev/null  #suppress error message

                if [ $? -ne 0 ]; then
                    echo "ERROR: Failed to copy  "$dir1/$file" to "$backup_dir". Permission denied or file locked."
                    errors=$((errors+1))
                    continue
                fi    

                copied=$((copied+1))
                copied_size=$((copied_size+$(stat -c%s "$dir1/$file")))                
            fi
            
        elif [ -d "$dir1/$file" ]; then
            echo "mkdir -p "$backup_dir/$file""

            if [ $check_flag == false ]; then
                mkdir -p "$backup_dir/$file" 2>/dev/null  #suppress error message

                if [ $? -ne 0 ]; then
                    echo "ERROR: Failed to create directory "$backup_dir/$file". Permission denied or invalid path."
                    errors=$((errors+1))
                    continue
                fi                    
            fi
            first_run_script "$dir1/$file" "$backup_dir/$file"
        fi
    done
}

backup() {

    local dir1="$1"
    local backup_dir="$2"

    #initialize counts locally for this directory
    local errors=0
    local warnings=0
    local updated=0
    local copied=0
    local deleted=0
    local copied_size=0
    local deleted_size=0


    for file_path in "$backup_dir"/*; do 

        if [ ! -e "$file_path" ]; then              #when dir is empty
            continue
        fi

        file=$(basename "$file_path")
        
        if [ ! -e "$dir1/$file" ] ; then          #if theres a file in backup that doesnt exist in dir1, delete
            
            file_size=$(stat -c%s "$backup_dir/$file")
            echo "rm -rf "$backup_dir/$file""

            if [ $check_flag == false ]; then
                rm -rf "$backup_dir/$file" 2>/dev/null  #suppress error message

                if [ $? -ne 0 ]; then
                    echo "ERROR: Failed to delete "$backup_dir/$file". Permission denied or file in use."
                    errors=$((errors+1))
                    continue
                fi                     
            fi

            deleted=$((deleted+1))
            deleted_size=$((deleted_size + file_size))

        fi
    done


    #files
    for file_path in "$dir1"/*; do

        file=$(basename "$file_path")

        #(-b)
        if [ -n "$tfile" ] && grep -q "^$file$" "$tfile" ; then        #search pattern in file, -q suppresses output
            continue
        fi

        #(-r)
        if [ -n "$regexpr" ] &&  ! [[ "$file" =~ $regexpr ]] ; then    #checks if file matches regexpr
            continue
        fi


        if [ -f "$dir1/$file" ]; then                                   #if its a file

            if [ ! -e "$backup_dir/$file" ] ; then                      #if it doesnt already exist in backup
                echo "cp -a "$dir1/$file" "$backup_dir/$file""

                if [ $check_flag == false ]; then
                    cp -a "$dir1/$file" "$backup_dir/$file" 2>/dev/null

                    if [ $? -ne 0 ]; then                               #if failed to copy, exit iteration
                        echo "ERROR: Failed to copy  "$dir1/$file" to "$backup_dir". Permission denied or file locked."
                        errors=$((errors+1))
                        continue
                    fi 
                fi

                copied=$((copied+1))
                copied_size=$((copied_size+$(stat -c%s "$dir1/$file")))

            else                                                                #if it already exists in backup, compare last mod time
                time_dir1=$(stat -c %Y "$dir1/$file")                           #s since epoch
                time_backup=$(stat -c %Y "$backup_dir/$file")                   #s since epoch

                if [ $time_dir1 -gt $time_backup ]; then                        #if dir1/file is newer, copy         
                    echo "cp -a "$dir1/$file" "$backup_dir/$file""

                    if [ $check_flag == false ]; then   
                        cp -a "$dir1/$file" "$backup_dir/$file" 2>/dev/null     #suppress error message

                        if [ $? -ne 0 ]; then
                            echo "ERROR: Failed to copy  "$dir1/$file" to "$backup_dir". Permission denied or file locked."
                            errors=$((errors+1))
                            continue
                        fi 
                    fi

                    updated=$((updated+1))

                elif [ $time_dir1 -lt $time_backup ]; then                      #if backup/file is newer, warning
                    echo "WARNING: "$backup_dir/$file" is newer than "$dir1/$file". Should not happen."	
                    warnings=$((warnings+1))
                fi
            fi
        fi
    done

    #files from that directory have been processed, print summary - go to subdirs
    echo "While backuping $dir1: $errors Errors; $warnings Warnings; $updated Updated; $copied Copied (${copied_size}B); $deleted Deleted (${deleted_size}B)"

    #directories
    for subdir_path in "$dir1"/*; do

        subdir=$(basename "$subdir_path")

        #(-b)
        if [ -n "$tfile" ] && grep -q "^$subdir$" "$tfile" ; then        #search pattern in file, -q suppresses output
            continue
        fi

        if [ -d "$dir1/$subdir" ]; then 

            if [ ! -e "$backup_dir/$subdir" ] ; then                      #if it doesnt already exist in backup
                            
                echo "mkdir  "$backup_dir/$subdir""
                
                if [ $check_flag == false ]; then
                    mkdir -p "$backup_dir/$subdir"                             #create directory

                    if [ $? -ne 0 ]; then                                   #if failed to create, exit iteration
                        echo "ERROR: Failed to create directory "$backup_dir/$subdir". Permission denied or invalid path."
                        errors=$((errors+1))
                        continue
                    fi 
                    
                fi

            elif [ ! -d "$backup_dir/$subdir" ]; then

                echo "ERROR: "$backup_dir/$subdir" exists but is not a directory."
                errors=$((errors+1))
                continue
            fi

            backup "$dir1/$subdir" "$backup_dir/$subdir"     #recursive call to get all files in subdirectory    
        fi
    done

}



#### main ####

validate_entries "$@"

if [ $first_run == true ]; then
    first_run_script "$src_dir" "$dest_dir"
fi

backup "$src_dir" "$dest_dir"




