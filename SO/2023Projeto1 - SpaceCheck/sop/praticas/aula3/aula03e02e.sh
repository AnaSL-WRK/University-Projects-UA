#!/bin/bash

if if [[ $# -eq 1 ]]
then
    if [[ 5 -lt $1 && $1 -lt 10 ]]
    then 
        echo "O valor está entre 5 e 10"
    else
        echo "O valor não está entre 5 e 10"
    fi
else
    echo "Número de argumentos inválido"
fi