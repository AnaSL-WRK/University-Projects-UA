#Ana Loureiro, 104063
import torch
import torch.nn as nn


class PopArtLayer(nn.Module):
    #Linear layer with Pop-Art normalization.

    def __init__(self, in_features, out_features, beta=1e-4, eps=1e-5):
        super().__init__()

        self.beta = beta
        self.eps = eps
        self.linear = nn.Linear(in_features, out_features)

        #stats for unnormalized TD targets
        self.register_buffer("mu", torch.zeros(1))     # E[Y]
        self.register_buffer("nu", torch.ones(1))      # E[Y^2]
        self.register_buffer("sigma", torch.ones(1))   # std


    def forward(self, x, normalized = False):
        g = self.linear(x)

        if normalized:
            return g
        else:
            return self.sigma * g + self.mu


    def normalize(self, y):
        return (y - self.mu) / self.sigma

    
    @torch.no_grad()
    def update(self, y):
        #Update stats from a batch of TD targets 'y' + rescale
 
        if y.numel() == 0:
            return

        #flatten batch if needed
        if y.dim() > 1:
            y = y.view(-1)

        #save old stats
        mu_old = self.mu.clone()
        sigma_old = self.sigma.clone()

        #EMA updates for E[Y] and E[Y^2]
        batch_mean = y.mean()
        batch_sq_mean = (y ** 2).mean()

        self.mu.mul_(1.0 - self.beta).add_(self.beta * batch_mean)
        self.nu.mul_(1.0 - self.beta).add_(self.beta * batch_sq_mean)

        var = torch.clamp(self.nu - self.mu ** 2, min=self.eps)
        self.sigma.copy_(var.sqrt())

        #rescale weights/bias
        scale = sigma_old / self.sigma

        self.linear.weight.data.mul_(scale)
        b = self.linear.bias.data
        new_b = (sigma_old * b + mu_old - self.mu) / self.sigma
        self.linear.bias.data.copy_(new_b)

