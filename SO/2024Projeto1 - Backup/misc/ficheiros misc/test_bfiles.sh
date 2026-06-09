#!/bin/bash


# ./backup_files.sh tests/test_bfiles/source tests/test_bfiles/backup
# ./backup_files.sh -c tests/test_bfiles/source tests/test_bfiles/backup

rm -rf ./test_bfiles

mkdir -p ./test_bfiles/source ./test_bfiles/backup ./test_bfiles/backup/non_writable_dir

#create files (source)
echo "ficheiro1" > ./test_bfiles/source/file1.txt
echo "ficheiro2" > ./test_bfiles/source/file2.txt
echo "ficheiro3" > ./test_bfiles/source/file3.txt
echo "ficheiro com espacos" > ./test_bfiles/source/"file with spaces.txt"
echo "ficheiro com caracteres especiais" > ./test_bfiles/source/file@#$.txt
echo "ficheiro hidden" > ./test_bfiles/source/.hidden_file
echo "ficheiro grande e de diferente formato" > ./test_bfiles/source/large_file.dat
echo "ficheiro sem permissoes" > ./test_bfiles/source/restricted.txt

#set timestamps (source)
touch -t 202411161203.30 ./test_bfiles/source/file2.txt     #newer than backup
touch -t 202411161157.20 ./test_bfiles/source/file3.txt     #older than backup

#create a nested directory (source/)
mkdir -p ./test_bfiles/source/subdir
echo "estou numa subdirectory" > ./test_bfiles/source/subdir/subdir_file.txt



############################


#create files (backup) 
#file1 should be copied without problems
echo "ficheiro2 antigo" > ./test_bfiles/backup/file2.txt
echo "ficheiro3 novo (erro)" > ./test_bfiles/backup/file3.txt
echo "ficheiro para apagar" > ./test_bfiles/backup/file_to_delete.txt
echo "ficheiro hidden" > ./test_bfiles/backup/.hidden_file_backup_delete
echo "ficheiro sem permissoes" > ./test_bfiles/backup/restricted_backup_delete.txt
echo "ficheiro em dir sem permissao" > ./test_bfiles/backup/non_writable_dir/file_inside.txt


#set timestamps (backup)
touch -t 202411161200.00 ./test_bfiles/backup/file2.txt   #older than source
touch -t 202411161202.00 ./test_bfiles/backup/file3.txt   #newer than source


#set permissions
chmod -r ./test_bfiles/source/restricted.txt            #no read permission on source file
chmod -w ./test_bfiles/backup/restricted_backup_delete.txt     #no write permission on backup
chmod -w ./test_bfiles/backup/non_writable_dir          #no write permission on directory

#create a file to use as directory
echo "not a directory" > ./test_bfiles/not_a_directory
