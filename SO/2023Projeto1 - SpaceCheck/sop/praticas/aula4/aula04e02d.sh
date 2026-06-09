function compare() 
{ 
    if [ $1 -gt $2 ]; then
        return 1
    elif [ $1 -lt $2 ]; then
        return 2
    else
        return 0
    fi
}


function numeric_to_string() 
{ 
    compare $1 $2
    case "$?" in 
        1) 
            echo "O primeiro número é maior que o segundo" 
            ;; 
        2) 
            echo "O primeiro número é menor que o segundo" 
            ;; 
        $?) 
            echo "O primeiro número é igual ao segundo" 
    esac 
    return 0
} 

echo "Digite o primeiro número: "
    read num1
echo "Digite o segundo número: "
    read num2

numeric_to_string $num1 $num2