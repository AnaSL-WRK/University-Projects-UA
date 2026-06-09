#Ana Loureiro, 104063
import numpy as np
from consts import COOL_DOWN



DIR_DIM = 4      # N,S,W,E
ACT_DIM = 5      # w,a,s,d,A


#state dict -> features the agent reads
class StateExtractor:

    def __init__(self):
        self.last_px = None
        self.last_py = None
        self.last_action = None     #last action (for momentum)
        self.estimated_cooldown = 0 

        self.prev_spider_pos = None
        self.prev_flee_pos = None

    #normalizes into [0,1]
    def norm(self, x, lo, hi):
        if hi <= lo: 
            return 0.0
        return float((x - lo) / (hi - lo))


    def col_clear(self, x, ya, yb, mushrooms):
        #check if column is clear between yA and yB
        mushroom_set = set(mushrooms)
        y_min = min(ya, yb)
        y_max = max(ya, yb)
        
        for y in range(y_min + 1, y_max):
            if (x, y) in mushroom_set:
                return False
        return True
    

    #cooldown helper
    def update_action(self, action_idx: int):
        self.last_action = action_idx
        if action_idx == 4: 
            self.estimated_cooldown = COOL_DOWN     #resets cooldown



    def extract(self, state, map_size):
        width, height = map_size
        px, py = state["bug_blaster"]["pos"]


    #mushrooms
        mushrooms = [tuple(m["pos"]) for m in state.get("mushrooms", [])]

        mushrooms_above = [y for (x, y) in mushrooms if (x == px and y < py)]
        mushrooms_left  = [x for (x, y) in mushrooms if (y == py and x < px)]
        mushrooms_right = [x for (x, y) in mushrooms if (y == py and x > px)]

        #nearest mushrooms
        mushrooms_block_above = (py - max(mushrooms_above)) if mushrooms_above else height
        mushrooms_block_left  = (px - max(mushrooms_left))  if mushrooms_left  else width
        mushrooms_block_right = (min(mushrooms_right) - px) if mushrooms_right else width

            

    #centipedes
        centipedes = state.get("centipedes", [])
        len_centipedes = len(centipedes)
        len_centipedes_norm = min(len_centipedes / 5.0, 1.0)  #[0,5]

        heads = [tuple(c["body"][-1]) for c in centipedes if c.get("body")]
        body_segments = [tuple(s) for c in centipedes for s in c.get("body", [])[:-1]]
        all_segments = body_segments + heads

        #total segment count
        total_segments = len(body_segments) + len(heads)
        segment_density = min(total_segments / 50.0, 1.0)


        if all_segments:
            #nearest segment
            nearest_seg_dx, nearest_seg_dy = min(((x - px, y - py) for (x, y) in all_segments),key=lambda t: abs(t[0]) + abs(t[1]))

            #highest and lowest centipede segment in the map
            ys = [y for (_, y) in all_segments]
            top_seg_y = min(ys)
            bottom_seg_y = max(ys)

            same_col_centipede_clear = float(any((cx == px and cy < py and self.col_clear(px, py, cy, mushrooms)) for (cx, cy) in all_segments))
        
        else:
            nearest_seg_dx, nearest_seg_dy = (width, height)
            top_seg_y = height - 1
            bottom_seg_y = 0
            same_col_centipede_clear = 0.0


        #direction: NORTH=0, EAST=1, SOUTH=2, WEST=3
        nearest_head_dir = np.zeros(4, dtype=np.float32)
        if heads and centipedes:
            nearest_head_idx = min(range(len(heads)), key=lambda i: abs(heads[i][0]-px) + abs(heads[i][1]-py))
            centipede_directions = [c.get("direction", 1) for c in centipedes]

            if nearest_head_idx < len(centipede_directions):
                direction = centipede_directions[nearest_head_idx]
                if 0 <= direction <= 3:
                    nearest_head_dir[direction] = 1.0


    #spider
        spider = state.get("spider")
        spider_alive = 1.0 if spider and spider.get("alive") else 0.0

        if spider_alive:
            sx, sy = spider["pos"]

            #relative position
            spider_dx = self.norm(sx - px, -width, width)
            spider_dy = self.norm(sy - py, -height, height)
            spider_same_col = float(sx == px)
            spider_same_row = float(sy == py)

            #velocity to check dir
            if self.prev_spider_pos is not None:
                psx, psy = self.prev_spider_pos
                spider_vx = self.norm(sx - psx, -width, width)
                spider_vy = self.norm(sy - psy, -height, height)
            else:
                spider_vx = 0.0
                spider_vy = 0.0

            self.prev_spider_pos = (sx, sy)

        else:
            spider_dx = spider_dy = 0.0
            spider_same_col = spider_same_row = 0.0
            spider_vx = spider_vy = 0.0
            self.prev_spider_pos = None



    #flee
        flee = state.get("flee")
        flee_alive = 1.0 if flee and flee.get("alive") else 0.0

        if flee_alive:
            fx, fy = flee["pos"]
            flee_dx = self.norm(fx - px, -width, width)
            flee_dy = self.norm(fy - py, -height, height)
            flee_same_col = float(fx == px)
            flee_same_row = float(fy == py)

            if self.prev_flee_pos is not None:
                pfx, pfy = self.prev_flee_pos
                flee_vx = self.norm(fx - pfx, -width, width)
                flee_vy = self.norm(fy - pfy, -height, height)
            else:
                flee_vx = 0.0
                flee_vy = 0.0

            self.prev_flee_pos = (fx, fy)
        else:
            flee_dx = flee_dy = 0.0
            flee_same_col = flee_same_row = 0.0
            flee_vx = flee_vy = 0.0
            self.prev_flee_pos = None


    #dangers
        danger_parts = all_segments

        #bottom rows (2)
        bottom_y0 = max(0, height - 2)
        bottom_band = [(x,y) for (x,y) in danger_parts if y >= bottom_y0]
        danger_band_occupied = float(len(bottom_band) > 0)
        if bottom_band:
            bottom_band_dx = min(abs(x - px) for (x, _) in bottom_band)
        else:
            bottom_band_dx = width

        #same row
        same_row_parts = [(x, y) for (x, y) in danger_parts if y == py]
        same_row_threat = float(len(same_row_parts) > 0)
        if same_row_parts:
            same_row_min_dist = min(abs(x - px) for (x, _) in same_row_parts)
        else:
            same_row_min_dist = width


        #distance to nearest threat
        if all_segments:
            nearest_seg_dist = abs(nearest_seg_dx) + abs(nearest_seg_dy)
            nearest_seg_dist_norm = self.norm(nearest_seg_dist, 0, width + height)
        else:
            nearest_seg_dist_norm = 1.0
        
        #Inverse distance (higher = closer = more important)
        inverse_seg_dist = 1.0 - nearest_seg_dist_norm
        
    #player movement

        #intended direction (keypress)
        player_dir = np.zeros(4, dtype=np.float32)
        if self.last_action in [0, 1, 2, 3]:  #movement only
            player_dir[self.last_action] = 1.0

        
        #actual movement
        if self.last_px is None:
            dx, dy = 0.0, 0.0
        else:
            dx = float(px - self.last_px)
            dy = float(py - self.last_py)

        self.last_px = px
        self.last_py = py
        
        dx_norm = np.clip(dx, -1.0, 1.0)
        dy_norm = np.clip(dy, -1.0, 1.0)


        #movement helper
        mushrooms_set = set(mushrooms)
        free_left  = float((px-1, py) not in mushrooms_set and px-1 >= 0)
        free_right = float((px+1, py) not in mushrooms_set and px+1 < width)
        free_up    = float((px, py-1) not in mushrooms_set and py-1 >= 0)
        free_down  = float((px, py+1) not in mushrooms_set and py+1 < height)


    #blasts
        blasts = state.get("blasts", [])

        #shooting cooldown
        if self.estimated_cooldown > 0:
            self.estimated_cooldown -= 1
        
        cooldown_norm = np.clip(self.estimated_cooldown, 0.0, COOL_DOWN) / COOL_DOWN

        #check if theres a blast in the player column
        player_col_has_blast = float(any(bx == px for (bx, by) in blasts))




        base_features = np.array([
            #player (2)
            self.norm(px, 0, width-1), 
            self.norm(py, 0, height-1),

            #mushrooms (3)
            self.norm(mushrooms_block_above, 0, height),
            self.norm(mushrooms_block_left,  0, width),
            self.norm(mushrooms_block_right, 0, width),
            
            #centipede (7)
            self.norm(nearest_seg_dx, -width, width),
            self.norm(nearest_seg_dy, -height, height),
            self.norm(top_seg_y, 0, height - 1),
            self.norm(bottom_seg_y, 0, height - 1),
            same_col_centipede_clear,
            len_centipedes_norm,
            segment_density,

            #nearest head direction (4)
            nearest_head_dir[0],
            nearest_head_dir[1],
            nearest_head_dir[2],
            nearest_head_dir[3],
            
            #spider (7)
            spider_alive,
            spider_dx,
            spider_dy,
            spider_same_col,
            spider_same_row,
            spider_vx,
            spider_vy,

            #flee (7)
            flee_alive,
            flee_dx,
            flee_dy,
            flee_same_col,
            flee_same_row,
            flee_vx,
            flee_vy,
            
            #dangers (5)
            danger_band_occupied,
            self.norm(bottom_band_dx, 0, width),
            same_row_threat,
            self.norm(same_row_min_dist, 0, width),  
            inverse_seg_dist,  
            
            #blasts (1)
            player_col_has_blast,
            
            #movement (6)
            dx_norm,
            dy_norm,
            free_left, 
            free_right, 
            free_up, 
            free_down,
            
            #player direction (4)
            player_dir[0],
            player_dir[1],
            player_dir[2],
            player_dir[3],
            
            #cooldown (1)
            cooldown_norm,
        ], dtype=np.float32)  # 47 features
        

        #9x9 windows around the player
        #channels: 0 = mushroom, 1 = centipede, 2 = spider, 3 = flee
        grid_size = 9
        radius = grid_size // 2
        local_grid = []

        mushrooms_set = set(mushrooms)
        body_set = set(body_segments)
        head_set = set(heads)
        centipede_set = body_set.union(head_set)

        spider_set = set()
        if spider_alive:
            spider_set.add(tuple(spider["pos"]))

        flee_set = set()
        if flee_alive:
            flee_set.add(tuple(flee["pos"]))

        for dy_local in range(-radius, radius + 1):
            for dx_local in range(-radius, radius + 1):
                gx = px + dx_local
                gy = py + dy_local

                if 0 <= gx < width and 0 <= gy < height:
                    pos = (gx, gy)
                    c0 = 1.0 if pos in mushrooms_set else 0.0
                    c1 = 1.0 if pos in centipede_set   else 0.0
                    c2 = 1.0 if pos in spider_set      else 0.0
                    c3 = 1.0 if pos in flee_set        else 0.0
                else:
                    #outside map: all zeros
                    c0 = c1 = c2 = c3 = 0.0

                local_grid.extend([c0, c1, c2, c3])

        local_grid = np.array(local_grid, dtype=np.float32)  #9*9*4 = 324
        features = np.concatenate([base_features, local_grid], axis=0)  #47 + 324 = 371

        return features



