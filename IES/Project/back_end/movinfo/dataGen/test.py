
import random
import requests
import json
import secrets
from random_username.generate import generate_username
from passwordgenerator.pwgenerator import pw

def jprint(obj):
    # create a formatted string of the Python JSON object
    text = json.dumps(obj, sort_keys=True, indent=4)
    print(text)


def getMovieInfo(id):
    response = requests.get(f"https://api.themoviedb.org/3/movie/{id}?api_key=e0ffc67f3ad3a273b88c9c17acff3673").json()
    movie_name = response['title']
    return movie_name
   
#for i in range(250,750):
#    try:
#        print(getMovieInfo(i))
#    except:
#        pass


def email_generator():
    username = generate_username(1)[0]
    return f"{username}{secrets.token_hex(3)}@gmail.com"

#print(email_generator())
#
#
#
#print(pw(min_word_length=8,
#             max_word_length=10,
#             max_int_value=9,
#             number_of_elements=3,
#             no_special_characters=True))


import mysql
import mysql.connector
import requests


mydb = mysql.connector.connect(
  host="localhost",
  user="root",
  password="root",
  database="movinfo"
                    )

cursor = mydb.cursor()
mydb.commit()



#response = requests.get(f"https://api.themoviedb.org/3/genre/movie/list?api_key=e0ffc67f3ad3a273b88c9c17acff3673&language=en-US").json()
#test = response['genres']
#for block in test:
#    id = block['id']
#    name = block['name']
#    print(id)
#    print(name)

   # sql = "INSERT into movies (movie_id,age_restriction,movie_duration,movie_name,release_date,sinopse)\
   #       VALUES(%s, %s, %s, %s, %s, %s)"
   # vals = (id, age_restriction,movie_duration,movie_name,release_date, sinopse)
#
   # cursor.execute(sql, vals)
   # mydb.commit()
def TupleConverter(tuple):

    lst= ""
    for i in tuple:
        lst+=(str(i[0]))
    return lst

#("""SELECT genre_id from genres""")
#
#a = TupleConverter(cursor)
#
#genres = random.choices(a, k=3)
#print(genres)


sql = ("SELECT movie_id FROM movies ORDER BY RAND() LIMIT 1")
r = cursor.execute(sql)
print(r)