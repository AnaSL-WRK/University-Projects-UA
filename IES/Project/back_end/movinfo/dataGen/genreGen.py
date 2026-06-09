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

#testing
sql = ("""DELETE FROM genres""")
cursor.execute(sql)

#sql = ("""SELECT EXISTS (SELECT 1 FROM genres)""")
#result = cursor.execute(sql)

#if result == 0:
response = requests.get(f"https://api.themoviedb.org/3/genre/movie/list?api_key=e0ffc67f3ad3a273b88c9c17acff3673&language=en-US").json()
test = response['genres']

for block in test:
    id = block['id']
    name = block['name']

    sql = "INSERT into genres (genre_id, genre_name)\
        VALUES(%s, %s)"
    vals = (id, name)

    cursor.execute(sql, vals)
    mydb.commit()

