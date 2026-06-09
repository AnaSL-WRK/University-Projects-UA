#Ana Loureiro, 104063
import os, sys, asyncio, time
from typing import Any, Dict, Optional, Tuple
import numpy as np

from consts import TIMEOUT, Direction, COOL_DOWN
from game import Game
from RL_state_extractor import StateExtractor


class CentipedeOnlineEnv:
    #training env

    def __init__(self, game_fps = 100, player_name = "104063"):
        self.game_fps = int(game_fps)
        self.player = player_name
        self.loop = asyncio.new_event_loop()
        asyncio.set_event_loop(self.loop)

        self.game: Optional[Game] = None
        self.W, self.H = 40, 24

        #feature extractor
        self.extractor = StateExtractor()

        #training progress
        self.ep_len = 0
        self.total_steps = 0

        #score tracking for reward
        self.last_score = 0


    def _state(self):
        #get current game state
        assert self.game is not None

        if self.game._state:
            state = self.game._state
        else:
            state = {
                "centipedes": [c.json for c in self.game.centipedes],
                "bug_blaster": self.game.bug_blaster.json,
                "mushrooms": [m.json for m in self.game._mushrooms],
                "blasts": self.game._blasts,
                "spider": self.game.spider.json if self.game.spider else None,
                "flee": self.game.flee.json if self.game.flee else None,
                "step": self.game._step,
                "timeout": TIMEOUT,
                "score": self.game.score,
            }
        return state

    @staticmethod
    def _col_clear(x: int, ya: int, yb: int, mushroom_set):
        #check if column is clear between ya and yb
        y_min, y_max = min(ya, yb), max(ya, yb)
        for y in range(y_min + 1, y_max):
            if (x, y) in mushroom_set:
                return False
        return True

   
    def reset(self):
        #reset environment

        #create new game
        self.game = Game(game_speed=self.game_fps)
        self.game.start(players_names=[self.player])

        #reset state
        self.extractor = StateExtractor()
        self.ep_len = 0
        self.last_score = 0

        #run a bit to get game state
        start_t = time.time()
        for _ in range(30):
            self.loop.run_until_complete(self.game.next_frame())
            state = self._state()
            centi_ok = bool(state.get("centipedes")) and any(c.get("body") for c in state["centipedes"])
            if self.game.running and (centi_ok or state.get("step", 0) >= 3):
                break
            if (time.time() - start_t) > 2.0:
                break

        #map info
        info = self.game.info()
        self.W, self.H = info["size"]

        #current state and extract features
        state = self._state()
        obs = self.extractor.extract(state, (self.W, self.H))

        #initialize last_score
        self.last_score = state.get("score", 0)

        info = {
            "score": state.get("score", 0),
            "step": state.get("step", 0),
            "centipedes": len(state.get("centipedes", [])),
        }

        return obs, info

  
    def _calculate_reward(self, state, action):
        W, H = self.W, self.H
        px, py = state["bug_blaster"]["pos"]

        reward = 0.0

    #base reward from game score (scaled)
        cur_score = state.get("score", 0)
        score_delta = cur_score - self.last_score
        self.last_score = cur_score

        #100 pts = +2.0, 1000 pts = +20.0
        reward += score_delta / 50.0

        #survival reward per step
        reward += 0.05

    #positioning rewards
        centipedes = state.get("centipedes", [])
        if centipedes:
            all_y = [y for c in centipedes for (x, y) in c.get("body", [])]
            if all_y:
                avg_centipede_y = float(np.mean(all_y))
                #reward being below centipedes
                if py > avg_centipede_y + 5:
                    reward += 0.1
                elif py < avg_centipede_y - 10:
                    reward -= 0.05

    #shooting efficiency
        if action == 4:  # shooting
            heads = []
            for c in centipedes:
                body = c.get("body")
                if body:
                    heads.append(tuple(body[-1]))

            mushrooms = set(tuple(m["pos"]) for m in state.get("mushrooms", []))

            good_shot = False
            for hx, hy in heads:
                if hx == px and hy < py:
                    if self._col_clear(px, py, hy, mushrooms):
                        dist = abs(hy - py)
                        distance_factor = 1.0 / (1.0 + dist / 10.0)
                        good_shot = True
                        break

            if good_shot:
                #reward for a good shot
                reward += 0.5 * distance_factor
            else:
                #penalty for bad shot
                reward -= 0.02


    #spider
        spider = state.get("spider")
        if spider and spider.get("alive"):
            sx, sy = spider["pos"]
            spider_dist = abs(sx - px) + abs(sy - py)

            #good vertical line to shoot spider
            if sx == px and sy < py:
                reward += 0.3

            #too close to spider 
            if spider_dist <= 2:
                reward -= 0.5

          

    #flea
        flee = state.get("flee")
        if flee and flee.get("alive"):
            fx, fy = flee["pos"]
            if fx == px and fy < py:
                reward += 0.2

    #centipede proximity penalties
        all_segments = []
        for c in centipedes:
            body = c.get("body")
            if body:
                all_segments.extend(body)

        if all_segments:
            min_dist = min(abs(sx - px) + abs(sy - py) for (sx, sy) in all_segments)
            if min_dist <= 1:
                reward -= 2.0

            elif min_dist <= 2:
                reward -= 1.0
                
            elif min_dist <= 3:
                reward -= 0.25
  


        return float(reward)


    def step(self, action: int):
        #execute action and return observation, reward, done, info
        self.ep_len += 1
        self.total_steps += 1

        action_map = {0: "w", 1: "a", 2: "s", 3: "d", 4: "A"}
        key = action_map.get(action, "")

        #update extractor
        self.extractor.update_action(action)

        #execute action in game
        if key:
            self.game.keypress(self.player, key)

        #advance one frame
        self.loop.run_until_complete(self.game.next_frame())

        #new state / features
        state = self._state()
        obs = self.extractor.extract(state, (self.W, self.H))

        #current reward
        raw_reward = self._calculate_reward(state, action)

        done = (not self.game.running) or (self.ep_len >= 3600)

        #reward adjustments based on final score / early death
        if done:
            final_score = state.get("score", 0)
            #score bonus
            if final_score >= 2000:
                raw_reward += 10.0 + 10.0 * ((final_score - 2000) // 1000)
            
            elif final_score >= 1000:
                raw_reward += 10.0
            
            elif final_score >= 500:
                raw_reward += 5.0

            #early death penalty
            if self.ep_len < 100:
                raw_reward -= 20.0
            elif self.ep_len < 300:
                raw_reward -= 15.0

            

        obs_return = obs
        reward_return = float(raw_reward)
        done_return = done

        info = {
            "score": state.get("score", 0),
            "step": state.get("step", 0),
            "raw_reward": reward_return,
            "centipedes": len(state.get("centipedes", [])),
            "ep_len": self.ep_len,
            "total_steps": self.total_steps,
        }

        return obs_return, reward_return, done_return, info

    def close(self):
        #clean up resources
        try:
            self.loop.close()
        except Exception:
            pass
