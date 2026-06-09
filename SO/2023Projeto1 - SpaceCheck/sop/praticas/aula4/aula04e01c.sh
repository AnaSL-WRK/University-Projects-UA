#!/bin/bash
function imprime_msg2() 
{ 
  location=$(pwd)
  echo "Sou uma funçao importada de $location " 
  return 0 
} 
