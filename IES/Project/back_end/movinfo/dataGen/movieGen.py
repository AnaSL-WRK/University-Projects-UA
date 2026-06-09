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
sql = ("""DELETE FROM movies""")
cursor.execute(sql)

#sql = ("""SELECT EXISTS (SELECT 1 FROM movies)""")
#result = cursor.execute(sql)

#if result == None:

for id in range(250,750):
  try:
    response = requests.get(f"https://api.themoviedb.org/3/movie/{id}?api_key=e0ffc67f3ad3a273b88c9c17acff3673").json()
    age_restriction = response['adult']
    movie_duration = response['runtime']
    movie_name = response['title']
    poster = response['poster_path']
    release_date = response['release_date']
    sinopse = response['overview']

    sql = "INSERT into movies (movie_id,age_restriction,movie_duration,movie_name,poster,release_date,sinopse)\
          VALUES(%s, %s, %s, %s, %s, %s, %s)"
    vals = (id, age_restriction,movie_duration,movie_name,poster, release_date, sinopse)

    cursor.execute(sql, vals)
    mydb.commit()
  except:
    pass
