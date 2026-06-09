#Ana Loureiro, 104063
import os, random, argparse
import numpy as np
import torch
import torch.nn as nn
import torch.nn.functional as F
from collections import deque
from RL_DDQN import DDQN
from RL_rl_env import CentipedeOnlineEnv

torch.backends.cuda.matmul.allow_tf32 = True
torch.backends.cudnn.allow_tf32 = True
torch.set_float32_matmul_precision("high")


@torch.no_grad()
def evaluate_greedy(fps, net, device, episodes, max_ep_steps=3600):
    #runs greedy policy (epsilon=0) and returns average final score
    eval_env = CentipedeOnlineEnv(game_fps=fps, player_name="eval")
    scores = []

    try:
        for _ in range(episodes):
            obs, info = eval_env.reset()
            done = False
            steps = 0

            while not done and steps < max_ep_steps:
                obs_t = torch.from_numpy(obs).unsqueeze(0).float().to(device)
                qvals = net(obs_t)  # unnormalized Q(s,a)
                action = int(qvals.argmax(1).item())

                obs, _, done, info = eval_env.step(action)
                steps += 1

            scores.append(float(info.get("score", 0.0)))
    finally:
        eval_env.close()

    return float(np.mean(scores)) if scores else 0.0


class AdaptiveEpsilonSchedule:
    #decays epsilon from start to end (over decay_steps)
    def __init__(self, start=0.9, end=0.02, decay_steps=1_000_000):
        self.start = start
        self.end = end
        self.decay_steps = decay_steps

    def value(self, t: int) -> float:
        frac = min(1.0, float(t) / float(max(1, self.decay_steps)))
        eps = self.start + (self.end - self.start) * frac
        return float(eps)


class ReplayBuffer:
    #uniform replay buffer

    def __init__(self, capacity: int):
        self.capacity = capacity
        self.buffer = []
        self.position = 0

    def __len__(self):
        return len(self.buffer)

    def push(self, obs, act, rew, next_obs, done):
        if len(self.buffer) < self.capacity:
            self.buffer.append(None)
        self.buffer[self.position] = (obs, act, rew, next_obs, done)
        self.position = (self.position + 1) % self.capacity

    def sample(self, batch_size: int):
        idx = np.random.choice(len(self.buffer), batch_size, replace=False)
        obs_list  = [self.buffer[i][0] for i in idx]
        act_list  = [self.buffer[i][1] for i in idx]
        rew_list  = [self.buffer[i][2] for i in idx]
        nxt_list  = [self.buffer[i][3] for i in idx]
        done_list = [self.buffer[i][4] for i in idx]

        obs  = torch.from_numpy(np.stack(obs_list)).float()
        nxt  = torch.from_numpy(np.stack(nxt_list)).float()
        act  = torch.tensor(act_list, dtype=torch.long)
        rew  = torch.tensor(rew_list, dtype=torch.float32)
        done = torch.tensor(done_list, dtype=torch.float32)

        return obs, act, rew, nxt, done


if __name__ == "__main__":
    p = argparse.ArgumentParser()

    #Environment
    p.add_argument("--fps", type=int, default=800, help="Game FPS")
    p.add_argument("--n-step", type=int, default=1, help="n-step return length")

    #DDQN / Replay
    p.add_argument("--buffer-size", type=int, default=1_000_000)
    p.add_argument("--batch-size", type=int, default=256)
    p.add_argument("--gamma", type=float, default=0.995)

    #training 
    p.add_argument("--lr", type=float, default=3e-5)
    p.add_argument("--total-steps", type=int, default=1_500_000)
    p.add_argument("--start-steps", type=int, default=50_000)
    p.add_argument("--train-freq", type=int, default=1)
    p.add_argument("--updates-per-step", type=int, default=1)
    p.add_argument("--target-sync", type=int, default=2000)

    #exploration (epsilon)
    p.add_argument("--eps-start", type=float, default=0.9)
    p.add_argument("--eps-end", type=float, default=0.02)
    p.add_argument("--eps-decay", type=int, default=1_000_000)

    #max episode steps
    p.add_argument("--max-ep-steps", type=int, default=3600)

    #evaluation / checkpoints
    p.add_argument("--eval-interval", type=int, default=50_000)
    p.add_argument("--eval-episodes", type=int, default=10)
    p.add_argument("--best-out", type=str, default="")

    #output
    p.add_argument("--out", type=str, default="centipede_popart.pt")
    p.add_argument("--seed", type=int,  default=None)

    args = p.parse_args()
    if os.path.dirname(args.out):
        os.makedirs(os.path.dirname(args.out), exist_ok=True)

    #seeds
    if args.seed is not None:
        random.seed(args.seed)
        np.random.seed(args.seed)
        torch.manual_seed(args.seed)
        if torch.cuda.is_available():
            torch.cuda.manual_seed_all(args.seed)

    #settings
    torch.set_num_threads(4)
    os.environ["OMP_NUM_THREADS"] = "4"
    os.environ["MKL_NUM_THREADS"] = "4"
    torch.backends.cudnn.benchmark = True

    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    print(f"[train] Using device: {device}")

    #env
    env = CentipedeOnlineEnv(game_fps=args.fps)

    #input dim (auto get it)
    obs, info = env.reset()
    in_dim = int(obs.shape[0])
    print(f"[train] Input dimension: {in_dim}")
    print(f"[train] N-step: {args.n_step}, Gamma: {args.gamma}")

    #networks
    q_network = DDQN(in_dim=in_dim, n_actions=5, hidden=512, beta=1e-4).to(device)
    target_network = DDQN(in_dim=in_dim, n_actions=5, hidden=512, beta=1e-4).to(device)

    target_network.load_state_dict(q_network.state_dict())
    target_network.eval()

    print(f"[train] Network: {sum(p.numel() for p in q_network.parameters())} parameters")

    optimizer = torch.optim.Adam(
        q_network.parameters(),
        lr=args.lr,
        weight_decay=1e-5,
        eps=1e-5,
    )

    scheduler = torch.optim.lr_scheduler.CosineAnnealingWarmRestarts(optimizer, T_0=100000, T_mult=2, eta_min=1e-6)

    scaler = torch.amp.GradScaler("cuda", enabled=(device.type == "cuda"))

    rb = ReplayBuffer(args.buffer_size)
    eps_sched = AdaptiveEpsilonSchedule(args.eps_start, args.eps_end, args.eps_decay)


    n = max(1, int(args.n_step))
    n_queue = deque(maxlen=n)  #(obs, act, rew, next_obs, done)

    def nstep_push(obs, act, rew, next_obs, done):
        #holds 1-step transitions and push n-step transitions into rb
        n_queue.append((obs, act, float(rew), next_obs, float(done)))

        def push_one(k):
            #R = r0 + gamma*r1 + ... + gamma^(k-1)*r(k-1)
            R = 0.0
            for i in range(k):
                R += (args.gamma ** i) * n_queue[i][2]
            obs0, act0 = n_queue[0][0], n_queue[0][1]
            next_obs_k, done_k = n_queue[k - 1][3], n_queue[k - 1][4]
            rb.push(obs0, act0, float(R), next_obs_k, float(done_k))

        if len(n_queue) >= n:
            push_one(n)
            n_queue.popleft()

        if done:
            while len(n_queue) > 0:
                k = min(n, len(n_queue))
                push_one(k)
                n_queue.popleft()

    step = 0
    updates = 0
    episodes = 0
    ep_raw_return = 0.0
    ep_len = 0

    best_avg = -float("inf")
    best_path = args.best_out if args.best_out else args.out.replace(".pt", "_best.pt")

    recent_scores = deque(maxlen=100)
    recent_returns = deque(maxlen=100)

    print(f"[train] Starting training for {args.total_steps:,} steps")
    print(f"[train] Batch size: {args.batch_size}, Buffer: {args.buffer_size:,}")
    print(f"[train] Learning rate: {args.lr}, Train freq: {args.train_freq}")

    cur_obs = obs

    while step < args.total_steps:
        eps_t = eps_sched.value(step)

        #action selection
        if np.random.rand() < eps_t or step < args.start_steps:
            action = np.random.randint(0, 5)
        else:
            with torch.no_grad(), torch.amp.autocast("cuda", enabled=(device.type == "cuda")):
                obs_t = torch.from_numpy(cur_obs).unsqueeze(0).float().to(device)
                qv = q_network(obs_t)  # unnormalized Q(s,a)
                action = int(qv.argmax(1).item())

        #env step
        next_obs, reward, done, info = env.step(action)

        ep_raw_return += info.get("raw_reward", reward)
        ep_len += 1
        step += 1

        if not done and ep_len >= args.max_ep_steps:
            done = True

        nstep_push(cur_obs, action, reward, next_obs, done)

        #training update
        if len(rb) >= max(args.start_steps, args.batch_size) and (step % args.train_freq == 0):
            for _ in range(args.updates_per_step):
                obs_b, act_b, rew_b, nxt_b, done_b = rb.sample(args.batch_size)

                obs_b, nxt_b, act_b, rew_b, done_b = (
                    obs_b.to(device, non_blocking=True),
                    nxt_b.to(device, non_blocking=True),
                    act_b.to(device, non_blocking=True),
                    rew_b.to(device, non_blocking=True),
                    done_b.to(device, non_blocking=True),
                )

                with torch.amp.autocast("cuda", enabled=(device.type == "cuda")):
                    #current Q
                    q_vals = q_network(obs_b)
                    q_sa = q_vals.gather(1, act_b.view(-1, 1)).squeeze(1)

                    with torch.no_grad():
                        #DDQN target
                        q_next_online = q_network(nxt_b)
                        na = q_next_online.argmax(1, keepdim=True)
                        q_next_target = target_network(nxt_b)
                        nxt_q = q_next_target.gather(1, na).squeeze(1)

                        gamma_n = args.gamma if n <= 1 else (args.gamma ** n)
                        target = rew_b + (1.0 - done_b) * gamma_n * nxt_q

                        #Pop-Art update + normalize targets
                        q_network.update_popart(target.detach())
                        target_norm = q_network.normalize_targets(target)

                    #Q(s,a)
                    q_norm_all = q_network.q_normalized(obs_b)
                    q_sa_norm = q_norm_all.gather(1, act_b.view(-1, 1)).squeeze(1)

                    loss = F.smooth_l1_loss(q_sa_norm, target_norm)

                optimizer.zero_grad(set_to_none=True)
                scaler.scale(loss).backward()
                scaler.unscale_(optimizer)
                nn.utils.clip_grad_norm_(q_network.parameters(), 5.0)
                scaler.step(optimizer)
                scaler.update()
                scheduler.step()

                updates += 1
                if updates % args.target_sync == 0:
                    target_network.load_state_dict(q_network.state_dict())

        #episode end
        if done:
            episodes += 1
            recent_scores.append(info.get("score", 0))
            recent_returns.append(ep_raw_return)
            avg_score = np.mean(recent_scores) if recent_scores else 0.0

            if episodes % 10 == 0 or avg_score > 700:
                avg_return = np.mean(recent_returns) if recent_returns else 0.0
                print(
                    f"[train] ep={episodes} step={step} eps={eps_t:.3f} "
                    f"score={info.get('score',0)} (avg={avg_score:.1f}) "
                    f"return={ep_raw_return:.2f} (avg={avg_return:.2f}) "
                    f"len={ep_len} buffer={len(rb)}"
                )

            obs, info = env.reset()
            cur_obs = obs
            ep_raw_return = 0.0
            ep_len = 0
        else:
            cur_obs = next_obs

        #logs
        if step % 50_000 == 0 and step > 0:
            avg_score = np.mean(recent_scores) if recent_scores else 0.0
            print(
                f"[train] step={step} eps={eps_t:.3f} buffer={len(rb)} "
            )

        #periodic evaluation
        if step % args.eval_interval == 0 and step > 0:
            print(f"[eval] Running evaluation at step {step}...")
            avg = evaluate_greedy(
                args.fps, q_network, device,
                episodes=args.eval_episodes,
                max_ep_steps=args.max_ep_steps
            )

            if avg > best_avg:
                best_avg = avg
                torch.save(q_network.state_dict(), best_path)
                print(f"[eval] New best avg={avg:.1f} : saved {best_path}")

        #periodic checkpoint
        if step % 250_000 == 0 and step > 0:
            checkpoint_path = args.out.replace(".pt", f"_step{step}.pt")
            torch.save(q_network.state_dict(), checkpoint_path)

    torch.save(q_network.state_dict(), args.out)
    env.close()
    print("\n" + "=" * 60)
    print(f"[train] Final model saved : {args.out}")
    print(f"[train] Best model (avg={best_avg:.1f}) : {best_path}")
    print("=" * 60)
