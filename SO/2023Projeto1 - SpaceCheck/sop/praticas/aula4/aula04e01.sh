#!/bin/bash

source ./aula04e01c.sh

function imprime_msg() 
{ 
  date=$(date +%d/%m/%Y)
  pc=$(hostname)
  user=$(whoami)
  echo "A minha primeira funcao $date at $user at $pc"
  imprime_msg2
  return 0 
} 
imprime_msg