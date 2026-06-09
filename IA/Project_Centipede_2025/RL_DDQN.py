#Ana Loureiro, 104063
import torch
import torch.nn as nn
from RL_PopArt_layer import PopArtLayer

#channels (5) - 0: mushrooms, 1: centipede body, 2: head, 3: blasts, 4: player
#actions (5) - w, a, s, d, A


class DDQN(nn.Module):
    #Dueling DDQN with Pop-Art on [V, A_1..A_n]
    #hidden val = 512

    def __init__(self, in_dim, n_actions, hidden=512, beta = 1e-4):
        super().__init__()

        self.in_dim = in_dim
        self.n_actions = n_actions


        self.feature = nn.Sequential(
            nn.Linear(in_dim, hidden), nn.ReLU(),
            nn.Linear(hidden, hidden), nn.ReLU(),
        )
        
        #Pop-Art head: [V, A1, ..., A_n_actions]
        self.popart_head = PopArtLayer(hidden, 1 + n_actions, beta=beta)

        self._init_weights()


    def _init_weights(self):
        for m in self.modules():
            if isinstance(m, nn.Linear):
                nn.init.orthogonal_(m.weight, gain=1.0)
                if m.bias is not None:
                    nn.init.zeros_(m.bias)


    def _get_value(self, out):
            value = out[:, :1]              #[B, 1]
            return value


    def _get_advantage(self, out):
            advantage = out[:, 1:]          #[B, n_actions]
            return advantage


    def forward(self, state):
        feature = self.feature(state)
        out = self.popart_head(feature, normalized=False)         
        value = self._get_value(out)
        advantage = self._get_advantage(out)                 

        #Q(s,a) = V(s) + A(s,a) - mean_a A(s,a)
        q = value + (advantage - advantage.mean(dim=1, keepdim=True))
        return q



    def q_normalized(self, state):
        feature = self.feature(state)
        out_norm = self.popart_head(feature, normalized=True)     
        value_norm = self._get_value(out_norm)
        advantage_norm = self._get_advantage(out_norm)

        q_norm = value_norm + (advantage_norm - advantage_norm.mean(dim=1, keepdim=True))
        return q_norm



    @torch.no_grad()
    def update_popart(self, targets):
        self.popart_head.update(targets)


    def normalize_targets(self, targets):
        return self.popart_head.normalize(targets)
