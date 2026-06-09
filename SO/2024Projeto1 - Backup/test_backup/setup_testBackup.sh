#!/bin/bash

# ./backup_files.sh -c test_backup/source test_backup/backup
# ./backup_files.sh test_backup/source test_backup/backup

# ./backup.sh test_backup/source test_backup/backup
# ./backup.sh -c test_backup/source test_backup/backup
# ./backup.sh -b test_backup/fileIgnore.txt test_backup/source test_backup/backup
# ./backup.sh -r "file[0-9].txt" test_backup/source test_backup/backup

# ./backup_summary.sh -c test_backup/source test_backup/backup
# ./backup_summary.sh -b test_backup/fileIgnore.txt test_backup/source test_backup/backup
# ./backup_summary.sh -r "file[0-9].txt" test_backup/source test_backup/backup


# ./backup_check.sh test_backup/source test_backup/backup

rm -rf backup source
rm -f fileIgnore.txt not_a_directory

mkdir -p  source  backup  backup/non_writable_dir

#create files (source)
echo "ficheiro1" >  source/file1.txt
echo "ficheiro2" >  source/file2.txt
echo "ficheiro3" >  source/file3.txt
echo "ficheiro com espacos" >  source/"file with spaces.txt"
echo "ficheiro com caracteres especiais" >  source/file@#$.txt
echo "ficheiro hidden" >  source/.hidden_file
echo "ficheiro grande e de diferente formato" >  source/large_file.dat
echo "ficheiro sem permissoes" >  source/restricted.txt

#timestamps (source)
touch -t 202411161203.30  source/file2.txt     #newer than backup
touch -t 202411161157.20  source/file3.txt     #older than backup

#nested directories (source/)
mkdir -p  source/subdir
echo "estou numa subdir" >  source/subdir/subdir_file.txt
mkdir -p  source/subdir/subsubdir
echo "estou numa subsubdir" >  source/subdir/subsubdir/subsubdir_file.txt


############################


#create files (backup) 
echo "ficheiro2" >  backup/file2.txt
echo "ficheiro3 novo (erro)" >  backup/file3.txt
echo "ficheiro para apagar" >  backup/file_to_delete.txt
echo "ficheiro hidden" >  backup/.hidden_file_backup_delete
echo "ficheiro sem permissoes" >  backup/restricted_backup_delete.txt
echo "ficheiro em dir sem permissao" >  backup/non_writable_dir/file_inside.txt


#timestamps (backup)
touch -t 202411161200.00  backup/file2.txt   #older than source
touch -t 202411161202.00  backup/file3.txt   #newer than source


#set permissions
chmod 000  source/restricted.txt                    #no read permission on source
chmod 000  backup/restricted_backup_delete.txt      #no write permission on backup
chmod 000  backup/non_writable_dir                  #no write permission on directory


#create a file to simulate a non-directory backup path
echo "not a directory" >  not_a_directory

#create a file with a list of files to exclude (-b)
echo "file1.txt" > fileIgnore.txt
echo "file with spaces.txt" >> fileIgnore.txt
echo "subdir_file.txt" >> fileIgnore.txt
echo "large_file.dat" >> fileIgnore.txt

