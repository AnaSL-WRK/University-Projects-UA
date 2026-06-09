#Ana Loureiro, 104063
import os, sys
import torch
from RL_state_extractor import StateExtractor
from RL_DDQN import DDQN

import asyncio
import getpass
import json
import os
import pygame
import websockets


#actions: w, a, s, d, A   (5)
IDX_TO_ACTION = {0: "w", 1: "a", 2: "s", 3: "d", 4: "A"}

#model to load
MODEL_PATH = os.path.join(os.path.dirname(__file__), "centipede_model.pt")


device = None
net = None
extractor = None


def _lazy_init():
    #load model, initialize network
    global device, net, extractor

    #skip
    if net is not None:
        return


    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    extractor = StateExtractor()

    in_dim = 371
    n_actions = 5
    net = DDQN(in_dim, n_actions).to(device)


    if os.path.isfile(MODEL_PATH):
        net.load_state_dict(torch.load(MODEL_PATH, map_location=device, weights_only=True))
        net.eval()
        print(f"Loaded: {MODEL_PATH}")

    else:
        print(f"Error: Model not found at {MODEL_PATH}")
        sys.exit(1)


def decide_action(state, map_size):

    _lazy_init()

    #ERROR
    if net is None or extractor is None:
        print("Error: Model not initialized!")
        sys.exit(1)


    if "highscores" in state:
        return ""
    
    try:
        #get data from state
        data = extractor.extract(state, map_size)
        obs_t = torch.from_numpy(data).unsqueeze(0).float().to(device)

        #get Q-values and select best action
        with torch.no_grad():
            q_values = net(obs_t)           # [1, 5]
            action_idx = int(q_values.argmax(1).item())
        
        #cooldown if 'A'
        extractor.update_action(action_idx)
        action = IDX_TO_ACTION.get(action_idx, "A")       #if fail, shoot
        return action

    except Exception as e:
        print(f"Error: {e}")
        return




async def agent_loop(server_address="localhost:8000", agent_name="104063"):
    async with websockets.connect(f"ws://{server_address}/player") as websocket:
        # Receive information about static game properties

        await websocket.send(json.dumps({"cmd": "join", "name": agent_name}))

        while True:
            try:
                state = json.loads(await websocket.recv())  # receive game update, this must be called timely or your game will get out of sync with the server
                
                if "size" in state:
                    map_size = state["size"]
                    continue

            
                # get action from agent
                action = decide_action(state, map_size)
              
                
                if action:
                    await websocket.send(json.dumps({"cmd": "key", "key": action})) # send key command to server

                if "highscores" in state:
                    print("Game over, highscores:", state["highscores"])
                    return
                
                
            except websockets.exceptions.ConnectionClosedOK:
                print("Server has cleanly disconnected us")
                return
            
            except Exception as e:
                print("Error:", e)
                return



# DO NOT CHANGE THE LINES BELLOW
# You can change the default values using the command line, example:
# $ NAME='arrumador' python3 client.py
loop = asyncio.get_event_loop()
SERVER = os.environ.get("SERVER", "localhost")
PORT = os.environ.get("PORT", "8000")
NAME = os.environ.get("NAME", getpass.getuser())
loop.run_until_complete(agent_loop(f"{SERVER}:{PORT}", NAME))
