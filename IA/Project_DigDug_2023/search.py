#movement
import random


class DD:
    def __init__(self, dd, max_y, max_x, game,enemy_positions, enemy_dict, rocks):
        self.max_y = max_y
        self.max_x = max_x
        self.map = game.map
        self.digdug_spawn = dd
        self.game = game
        self.enemy_positions = enemy_positions
        self.rocks = rocks
        self.enemy_dict = enemy_dict
  
    
    def get_nearest_enemy(self, current_position):
        # Find the nearest enemy to the current position
        return min(self.enemy_positions, key=lambda e: self.distance(current_position, e))
    


    def distance(self, pos1, pos2):
        pos1 = tuple(pos1)
        pos2 = tuple(pos2)

        # Calculate Manhattan distance between two positions
        return abs(pos1[0] - pos2[0]) + abs(pos1[1] - pos2[1])
 

    def is_moving_parallel(self, current_position, enemy_position):

        dd_x, dd_y = current_position
        enemy_x, enemy_y = enemy_position
        

        # Calculate the differences in x and y positions
        delta_x = abs(dd_x - enemy_x)
        delta_y = abs(dd_y - enemy_y)


        if ((delta_x in [0,1,2] and 1 <= delta_y <= 2) or (delta_y in [0,1,2] and 1 <= delta_x <= 2)):
            return True
        
        return False
        

    def handle_parallel_movement(self, current_position, enemy_pos):
        dd_x, dd_y = current_position
        enemy_x, enemy_y = enemy_pos

        # Calculate the differences in x and y positions
        delta_x = abs(dd_x - enemy_x)
        delta_y = abs(dd_y - enemy_y)
      

    
        if self.enemy_dict[enemy_pos] == 0 or self.enemy_dict[enemy_pos] == 2:
            #cols
            if delta_x == 1:
                next_x = dd_x - 1 if enemy_x > dd_x else dd_x + 1
                if self.is_valid_move([next_x, dd_y]):
                    return 'a' if enemy_x > dd_x  else 'd'
            
            if delta_x == 2:
                if delta_y not in [0,1]:
                    return ' '
                else:
                    next_x = dd_x - 1 if enemy_x > dd_x else dd_x + 1
                    if self.is_valid_move([next_x, dd_y]):
                        return 'd' if enemy_x > dd_x  else 'a'

    
        else:
            #rows
            if delta_y == 1:
                next_y = dd_y - 1 if enemy_y > dd_y else dd_y + 1
                if self.is_valid_move([dd_x, next_y]):
                    return 'w' if enemy_y > dd_y else 's'
                    
            if delta_y == 2:
                if delta_x not in [0,1]:
                    return ' '
                
                else:
                    next_y = dd_y - 1 if enemy_y > dd_y else dd_y + 1
                    if self.is_valid_move([dd_x, next_y]):
                        return 's' if enemy_y > dd_y else 'w'

        # Default action if no other conditions are met
        return ' '

        
       

    def pathfinding(self, current_position):
        x1, y1 = current_position
        nearest_enemy = self.get_nearest_enemy(current_position)
        x2, y2 = nearest_enemy
        dx = x2 - x1
        dy = y2 - y1

        if self.is_moving_parallel(current_position, nearest_enemy): #and self.enemy_dict[nearest_enemy][1] == 'Fygar':
           parallel_move_action = self.handle_parallel_movement(current_position, nearest_enemy)
           return parallel_move_action
        
        if abs(dx) > 2 or abs(dy) > 2:
            if abs(dx) > abs(dy):
                if dx > 0:
                    move_decision = self.is_valid_move([x1 + 1, y1])
                    if isinstance(move_decision, str):
                        return move_decision
                    elif move_decision:
                        return 'd'
                    
                elif dx < 0:
                    move_decision = self.is_valid_move([x1 - 1, y1])
                    if isinstance(move_decision, str):
                        return move_decision
                    elif move_decision:
                        return 'a'

            if abs(dy) > abs(dx):
                if dy > 0:
                    move_decision = self.is_valid_move([x1, y1 + 1])
                    if isinstance(move_decision, str):
                        return move_decision
                    elif move_decision:
                        return 's'
                    
                elif dy < 0:
                    move_decision = self.is_valid_move([x1, y1 - 1])
                    if isinstance(move_decision, str):
                        return move_decision
                    elif move_decision:
                        return 'w'
                
        else:
            # If Dig Dug is two blocks away, try to move away from the enemy
            if abs(dx) <= 2:
                if self.is_valid_move((x1 - 1, y1)) or self.is_valid_move((x1 + 1, y1)):
                    return 's' if dx > 0 else 'd'
            if abs(dy) <= 2:
                if self.is_valid_move((x1, y1 - 1)) or self.is_valid_move((x1, y1 + 1)):
                    return 'd' if dy > 0 else 's'

        return  ' '



    def is_valid_move(self, pos):

        # Check if the move is valid: in map boundaries, not an enemy, and not a rock
        x, y = pos

        if not (0 <= x <= self.max_x and 0 <= y <= self.max_y): #Digdug starts at [1,1]
            return False
        if pos in self.enemy_positions:
            return False
        if pos in self.rocks:
            return self.avoid_rock(pos, self.rocks)
        return True 


    def avoid_rock(self, current_position, rock_pos):
        safe_directions = ['w', 'a', 's', 'd']

        for rock in rock_pos:
            x_diff = current_position[0] - rock[0]
            y_diff = current_position[1] - rock[1]

            # Remove the direction that would cause a collision
            if x_diff == 0:  # If they are in the same column
                if y_diff == -1:  # Rock is below
                    safe_directions.remove('s')
                elif y_diff == 1:  # Rock is above
                    safe_directions.remove('w')

            if y_diff == 0:  # If they are in the same row
                if x_diff == -1:  # Rock is to the right
                    safe_directions.remove('d')
                elif x_diff == 1:  # Rock is to the left
                    safe_directions.remove('a')

            # Return a random safe direction
            if safe_directions:
                return random.choice(safe_directions)
            else:
                return None
            
