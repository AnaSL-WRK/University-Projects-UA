#!/bin/bash


shopt -s dotglob  #include hidden files in globbing pattern


validate_entries() {

    if [ $# -ne 2 ]; then         #min/max: dir1, backup
        echo "Usage: $0 dir_trabalho dir_backup"
        exit 1
    fi

    src_dir="$1"
    dest_dir="$2"


    if [ ! -d "$1" ]; then                            #dir1 has to exist and be a directory
        echo ""$1" does not exist or is not a directory. Please provide a valid directory to backup."
        exit 1
    fi


    if [ ! -e "$2" ]; then                            #if backup doesnt exist, exit
        echo ""$2" does not exist. Please provide a valid directory to compare files."
        exit 1         
      
    elif [ ! -d "$2" ]; then                          #if backup is not a directory, exit
        echo echo ""$2" is not a directory. Please provide a valid directory to compare files."
        exit 1

    elif [ ! "$(ls -A "$2")" ]; then
        echo ""$2" is empty."                         #if backup is empty, exit
        exit 1
    fi
}


compare_files() {

    local dir1="$1"
    local backup_dir="$2"

    #files
    for file_path in "$backup_dir"/*; do

        file=$(basename "$file_path")

        if [ -f "$dir1/$file" ]; then

                dir1_md5=$(md5sum "$dir1/$file" | awk '{ print $1 }')

                if [ $? -ne 0 ]; then
                    echo "Error: Cannot read "$dir1/$file"."
                    continue
                fi

                backup_md5=$(md5sum "$backup_dir/$file" | awk '{ print $1 }')

                if [ $? -ne 0 ]; then
                    echo "Error: Cannot read "$backup_dir/$file"."
                    continue
                fi

            if [ "$dir1_md5" != "$backup_md5" ]; then
                echo ""$dir1/$file" "$backup_dir/$file" differ."
            fi

        fi

    done

    #directories
    for subdir_path in "$dir1"/*; do

        subdir=$(basename "$subdir_path")

        if [ -d "$dir1/$subdir" ]; then
            compare_files "$dir1/$subdir" "$backup_dir/$subdir"      #recursive call to get all files in subdirectory
        fi
    done
}



#### main ####

validate_entries "$@"

compare_files "$src_dir" "$dest_dir"


