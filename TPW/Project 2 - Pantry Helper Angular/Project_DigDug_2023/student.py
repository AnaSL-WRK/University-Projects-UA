"""Example client."""
import asyncio
import getpass
import json
import os

# Next 4 lines are not needed for AI agents, please remove them from your code!
#import pygame
import websockets
from mapa import Map
from search import *




#pygame.init()
#program_icon = pygame.image.load("data/icon2.png")
#pygame.display.set_icon(program_icon)


#####
async def get_game_info():
    game_properties = None
    while game_properties is None:
        update = await svInfo.get()   # receive game update
        if "map" in update:
            game_properties = update
    return game_properties


def is_enemy_adjacent(dd_position, enemy_positions):
    x, y = dd_position
    for ex, ey in enemy_positions:
        if (x == ex and abs(y - ey) == 1) or (y == ey and abs(x - ex) == 1):
            return True
    return False


def get_attack_command():
    return "A"



async def auto(solution, game_properties=None):

    if game_properties == None:
        game_properties = await get_game_info()

        ## Setting map class
        map.hor_tiles = game_properties["size"][0]
        map.ver_tiles = game_properties["size"][1]
        map.map = (game_properties["map"])
        

    else:
        
        ddspawn = tuple(game_properties['digdug'])
        rocks = game_properties['rocks']
        rocks_info  =[rock["pos"] for rock in rocks]
        enemies = game_properties['enemies']
        enemy_info  =[[enemy["pos"] for enemy in enemies],[enemy["dir"] for enemy in enemies]]
        combined = list(zip(enemy_info[0], enemy_info[1]))
        e_dict = {tuple(coords): direction for coords, direction in combined}
        enemy_positions = list(e_dict.keys())
        
    
        dd_ai = DD(ddspawn, map.ver_tiles, map.hor_tiles, map , enemy_positions, e_dict, rocks_info)
        direction = dd_ai.pathfinding(ddspawn)

        if is_enemy_adjacent(ddspawn, enemy_positions):
            attack_command = get_attack_command()
            return  attack_command
               

        return direction



               

async def agent_loop(server_address="localhost:8000", agent_name="student"):
    """Example client loop."""
    async with websockets.connect(f"ws://{server_address}/player") as websocket:
        # Receive information about static game properties
        await websocket.send(json.dumps({"cmd": "join", "name": agent_name}))

        while True:
            try:
                update = json.loads(await websocket.recv()) 

                if "map" in update:
                    game_properties = update
                    await svInfo.put(game_properties)

                # Add the received state to the agent's information queue
                await svInfo.put(update)

                
                if "enemies" in update and update["enemies"] != []:
                    plan = await auto(solution, update)    
                    if plan == ' ':
                        await asyncio.sleep(0.1)
                    else:
                        for key in plan:
                            await websocket.send(json.dumps({"cmd": "key", "key": key}))
                            await asyncio.sleep(0.1)  # Sleep for a while to allow the game to process the key (10 fps)
                       
                else:
                    while "enemies" in update and update["enemies"] != []:
                        await asyncio.sleep(0.1)

            except websockets.exceptions.ConnectionClosedOK:
                print("Server has cleanly disconnected us")
                return

        


# DO NOT CHANGE THE LINES BELLOW
# You can change the default values using the command line, example:
# $ NAME='arrumador' python3 client.py
loop = asyncio.get_event_loop()
SERVER = os.environ.get("SERVER", "localhost")
PORT = os.environ.get("PORT", "8000")
NAME = os.environ.get("NAME", getpass.getuser())

map = Map()
svInfo = asyncio.Queue()  # Remove the loop parameter
solution = asyncio.Queue()  # Remove the loop parameter

initTask = loop.create_task(agent_loop(f"{SERVER}:{PORT}", NAME))
autoTask = loop.create_task(auto(solution))

loop.run_until_complete(asyncio.gather(initTask, autoTask))


loop.close()

