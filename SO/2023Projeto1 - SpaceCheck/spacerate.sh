#!/bin/bash

echo "SIZE NAME"
compare_files() {

if [ ! -f "$file1" ] || [ ! -f "$file2" ]; then
    echo "Both input files must exist."
    exit 1
fi


contains_n1=$(echo "$first_line1" | grep -- '-n')
contains_n2=$(echo "$first_line2" | grep -- '-n')
next_n1=$(echo "$first_line1" | grep -oP "(?<=-n\s).*")
next_n2=$(echo "$first_line2" | grep -oP "(?<=-n\s).*")

contains_d1=$(echo "$first_line1" | grep -- '-d')
contains_d2=$(echo "$first_line2" | grep -- '-d')
next_d1=$(echo "$first_line1" | grep -oP "(?<=-d\s).*")
next_d2=$(echo "$first_line2" | grep -oP "(?<=-d\s).*")

contains_s1=$(echo "$first_line1" | grep -- '-s')
contains_s2=$(echo "$first_line2" | grep -- '-s')
next_s1=$(echo "$first_line1" | grep -oP "(?<=-s\s).*")
next_s2=$(echo "$first_line2" | grep -oP "(?<=-s\s).*")

contains_l1=$(echo "$first_line1" | grep -- '-l')
contains_l2=$(echo "$first_line2" | grep -- '-l')
next_l1=$(echo "$first_line1" | grep -oP "(?<=-l\s).*")
next_l2=$(echo "$first_line2" | grep -oP "(?<=-l\s).*")

    if [ -n "$contains_n1" ] && [ -z "$contains_n2" ] || [ -z "$contains_n1" ] && [ -n "$contains_n2" ]; then
        echo "Both files need to have the same option [-n, -d, -s, -l], if they are used"
        exit 1
    else
        if  ! [ "$next_n1" = "$next_n2" ]; then
            echo "When using the same option [-n, -d, -s, -l], the same argument should be used"
        exit 1
        fi
    fi


    if [ -n "$contains_d1" ] && [ -z "$contains_d2" ] || [ -z "$contains_d1" ] && [ -n "$contains_d2" ]; then
        echo "Both files need to have the same option [-n, -d, -s, -l], if they are used"
        exit 1
    else
        if  ! [ "$next_d1" = "$next_d2" ]; then
            echo "When using the same option [-n, -d, -s, -l], the same argument should be used"
        exit 1
        fi
    fi


    if [ -n "$contains_s1" ] && [ -z "$contains_s2" ] || [ -z "$contains_s1" ] && [ -n "$contains_s2" ]; then
        echo "Both files need to have the same option [-n, -d, -s, -l], if they are used"
        exit 1
    else
        if  ! [ "$next_s1" = "$next_s2" ]; then
            echo "When using the same option [-n, -d, -s, -l], the same argument should be used"
        exit 1
        fi
    fi

    if [ -n "$contains_l1" ] && [ -z "$contains_l2" ] || [ -z "$contains_l1" ] && [ -n "$contains_l2" ]; then
        echo "Both files need to have the same option [-n, -d, -s, -l], if they are used"
        exit 1
    else
        if  ! [ "$next_l1" = "$next_l2" ]; then
            echo "When using the same option [-n, -d, -s, -l], the same argument should be used"
        exit 1
        fi
    fi

  # Create associative arrays to store the data
    declare -A data1

    # Read the first file and populate data1
    while IFS= read -r line; do
        size="${line%% *}"
        name="${line#* }"
        data1["$name"]=$size
    done < <(tail -n +2 "$file1")

    # Read the second file and calculate the differences
    while IFS= read -r line; do
        size="${line%% *}"
        name="${line#* }"

        if [[ -n "${data1["$name"]}" ]]; then
            if [[ "${data1["$name"]}" != "NA" && "$size" != "NA" ]]; then
                diff=$((size - ${data1["$name"]}))
            else
                diff=0
            fi
            unset "data1[$name]"
        else
            diff=$size
            echo "$diff $name NEW"
            continue
        fi
        echo "$diff $name"
    done < <(tail -n +2 "$file2")

    # Output any remaining entries in data1 (those that were in the first file but not in the second file)
    for name in "${!data1[@]}"; do
        if [[ "${data1["$name"]}" != "NA" ]]; then
            diff="$((0 - ${data1["$name"]}))" # Negate the value
        else
            diff=0
        fi
        echo "$diff $name DELETED"
    done
}


if [ "$#" -ne 2 ] && [ "$#" -ne 3 ]; then
    echo "Usage: $0 <file1> <file2>"
    exit 1
fi

file1="$1"
file2="$2"

first_line1=$(head -n 1 "$file1")
first_line2=$(head -n 1 "$file2")


differences=$(compare_files)

case "$3" in
    -n) echo "$differences" | sort -n ;;
    -r) echo "$differences" | sort -rn ;;
    -a) echo "$differences" | sort -k2 ;;
    *)  echo "$differences" ;;
esac