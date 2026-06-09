#!/bin/bash

first_run=false
check_flag=false
shopt -s dotglob  #include hidden files in globbing pattern


validate_entries() {

    if [ $# -ne 2 ] && [ $# -ne 3 ] ; then          #min: dir1, backup ; max dir1, backup, -c
        echo "Usage: $0 [-c] dir_trabalho dir_backup"
        exit 1
    fi

    while getopts "c" opt; do                       #validate options (-c)
        case "$opt" in
            c)
                check_flag=true
                ;;
            *)
                echo "Usage: $0 [-c] dir_trabalho dir_backup"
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
                mkdir -p "$2" 2>/dev/null  #suppress error message
                if [ $? -ne 0 ]; then                  #if failed to create, exit
                    echo "Error: Failed to create directory "$2". Permission denied or invalid path."
                    exit 1
                fi
                first_run=true                
        fi   
      
    elif [ ! -d "$2" ]; then                          #if backup is not a directory, exit
            echo ""$2" is not a directory. Please provide a valid directory to backup."
            exit 1

    elif [ ! "$(ls -A "$2")" ]; then
        first_run=true
    fi

}

first_run_script() {

    local dir1="$1"
    local backup_dir="$2"
    
    for file_path in "$dir1"/*; do

        file=$(basename "$file_path")

        if [ -f "$dir1/$file" ]; then 
            echo "cp -a "$dir1/$file" "$backup_dir/$file""

            if [ $check_flag == false ]; then
                cp -a "$dir1/$file" "$backup_dir" 2>/dev/null  #suppress error message

                if [ $? -ne 0 ]; then
                    echo "Error: Failed to copy  "$dir1/$file" to "$backup_dir". Permission denied or file locked."
                    continue
                fi                    
            fi

        elif [ -d "$src_dir/$file" ]; then
            continue                        #skip directories
        fi
    done
}

backup_files() {

    local dir1="$1"
    local backup_dir="$2"

    for file_path in "$backup_dir"/*; do 

        file=$(basename "$file_path")

        if [ ! -e "$dir1/$file" ] ; then          #if theres a file in backup that doesnt exist in dir1, delete
            echo "rm -rf "$backup_dir/$file""

            if [ $check_flag == false ]; then
                rm -rf "$backup_dir/$file" 2>/dev/null  #suppress error message

                if [ $? -ne 0 ]; then
                    echo "Error: Failed to delete "$backup_dir/$file". Permission denied or file in use."
                    continue
                fi                     
            fi
        fi
    done
    
    for file_path in "$dir1"/*; do

        file=$(basename "$file_path")

        if [ -f "$dir1/$file" ]; then 
            if [ ! -e "$backup_dir/$file" ] ; then         #if its a file and doesnt exist in backup, copy

                echo "cp -a "$dir1/$file" "$backup_dir/$file""
    
                if [ $check_flag == false ]; then
                    cp -a "$dir1/$file" "$backup_dir" 2>/dev/null  #suppress error message

                    if [ $? -ne 0 ]; then
                        echo "Error: Failed to copy  "$dir1/$file" to "$backup_dir". Permission denied or file locked."
                        continue
                    fi                    
                fi

            else                                                #if its a file and exists in backup, compare last mod time
                time_dir1=$(stat -c %Y "$dir1/$file")           #s since epoch
                time_backup=$(stat -c %Y "$backup_dir/$file")   #s since epoch

                if [ $time_dir1 -gt $time_backup ]; then        #if dir1/file is newer, copy         
                        echo "cp -a "$dir1/$file" "$backup_dir/$file""

                    if [ $check_flag == false ]; then   
                        cp -a "$dir1/$file" "$backup_dir" 2>/dev/null  #suppress error message

                        if [ $? -ne 0 ]; then
                            echo "Error: Failed to copy  "$dir1/$file" to "$backup_dir". Permission denied or file locked."
                            continue
                        fi 
                    fi

                elif [ $time_dir1 -lt $time_backup ]; then     #if file is newer, warning
                    echo "Warning: "$backup_dir/$file" is newer than "$dir1/$file". Should not happen."	
                fi
            fi
        fi
    done

}


#### main ####

validate_entries "$@"

if [ $first_run == true ]; then
    first_run_script "$src_dir" "$dest_dir"
fi

backup_files "$src_dir" "$dest_dir"


