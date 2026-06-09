import random
import mysql
import mysql.connector
import requests
from random_username.generate import generate_username
import secrets
from passwordgenerator.pwgenerator import pw
from extract import TupleConverter

mydb = mysql.connector.connect(
  host="localhost",
  user="root",
  password="root",
  database="movinfo"
                    )

cursor = mydb.cursor()
mydb.commit()

#testing
sql = ("""DELETE FROM users""")
cursor.execute(sql)
sql = ("ALTER TABLE users AUTO_INCREMENT = 1")
cursor.execute(sql)

#sql = ("""SELECT EXISTS (SELECT 1 FROM genres)""")
#result = cursor.execute(sql)

#if result == 0:

for i in range(100):
      username = generate_username(1)[0]
      email = f"{username}{secrets.token_hex(3)}@gmail.com"
      password = pw(min_word_length=8,
                  max_word_length=10,
                  max_int_value=9,
                  number_of_elements=3,
                  no_special_characters=True)


      sql = "INSERT into users (email,password,username)\
            VALUES(%s, %s, %s)"
      vals = (email,password,username)

      cursor.execute(sql, vals)

      mydb.commit()

      
            
            