# simulation/

这里的日志是 `SimMain` 跑出来的原始输出，可以直接复现：

```bash
javac -d build/algotest $(find src/main/java/com/evolvinghorde/algo -name '*.java')
java -cp build/algotest com.evolvinghorde.algo.sim.SimMain --gens=200 --births=8 --seed=2026
```

同一条命令会生成 `simulation/evolution-result.csv`（200 代逐代的 best/mean/sigma/各性状/killRate/avgLife）。
该文件体积较大且可由上述命令确定性重建（同一 seed 结果完全一致），因此没有提交到仓库。

| 文件 | 内容 |
|---|---|
| `evolution-log.txt` | 200 代主实验、内层学习消融、无选择压力对照组 |

关键结论：best 3.10（第 5 代）→ 8.74（第 200 代），池内均值 1.15 → 6.93；对照组同算力只到 5.46。
内层学习消融（同身体、本能打乱，60 条命）：前 10 条命 avgFit 3.83（冻结）vs 7.05（正常学习）。
