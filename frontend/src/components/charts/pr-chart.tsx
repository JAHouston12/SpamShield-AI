"use client";

import { useMemo, useState } from "react";
import { CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";

import { ChartTooltip } from "@/components/charts/chart-tooltip";
import { AXIS_PROPS, COLORS, SERIES_PALETTE } from "@/components/charts/theme";
import { cn } from "@/lib/utils";

interface Curve {
  key: string;
  name: string;
  average_precision: number;
  points: { x: number; y: number }[];
}

export function PrChart({ curves, initial }: { curves: Curve[]; initial: string[] }) {
  const [active, setActive] = useState<Set<string>>(new Set(initial));
  const colorOf = useMemo(
    () => Object.fromEntries(curves.map((c, i) => [c.key, SERIES_PALETTE[i % SERIES_PALETTE.length]])),
    [curves],
  );

  const data = useMemo(() => {
    const grid = curves[0]?.points ?? [];
    return grid.map((p, i) => {
      const row: Record<string, number> = { recall: p.x };
      curves.forEach((c) => (row[c.key] = c.points[i]?.y ?? 0));
      return row;
    });
  }, [curves]);

  const toggle = (k: string) =>
    setActive((prev) => {
      const next = new Set(prev);
      if (next.has(k)) {
        if (next.size > 1) next.delete(k);
      } else next.add(k);
      return next;
    });

  return (
    <div>
      <div className="mb-4 flex flex-wrap gap-1.5" role="group" aria-label="Toggle models on the precision-recall chart">
        {curves.map((c) => {
          const on = active.has(c.key);
          return (
            <button
              key={c.key}
              type="button"
              onClick={() => toggle(c.key)}
              aria-pressed={on}
              className={cn(
                "flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-xs transition-colors",
                on ? "border-transparent bg-secondary text-foreground" : "text-muted-foreground hover:text-foreground",
              )}
            >
              <span className="h-2 w-2 rounded-full" style={{ background: on ? colorOf[c.key] : COLORS.grid }} aria-hidden />
              {c.name}
              <span className="font-mono text-[10px] text-muted-foreground">AP {c.average_precision.toFixed(3)}</span>
            </button>
          );
        })}
      </div>
      <div style={{ height: 340 }} role="img" aria-label="Precision-recall curves for selected models">
        <ResponsiveContainer width="100%" height="100%">
          <LineChart data={data} margin={{ top: 8, right: 12, left: 0, bottom: 16 }}>
            <CartesianGrid stroke={COLORS.grid} strokeDasharray="3 3" />
            <XAxis
              dataKey="recall"
              type="number"
              domain={[0, 1]}
              {...AXIS_PROPS}
              tickFormatter={(t: number) => t.toFixed(1)}
              label={{ value: "Recall", position: "insideBottom", offset: -10, fill: COLORS.axis, fontSize: 12 }}
            />
            <YAxis
              type="number"
              domain={[0.7, 1]}
              {...AXIS_PROPS}
              tickFormatter={(t: number) => t.toFixed(2)}
              label={{ value: "Precision", angle: -90, position: "insideLeft", fill: COLORS.axis, fontSize: 12 }}
            />
            <Tooltip content={<ChartTooltip formatter={(v) => Number(v).toFixed(3)} />} />
            <Legend />
            {curves.map((c) =>
              active.has(c.key) ? (
                <Line key={c.key} type="monotone" dataKey={c.key} name={c.name} stroke={colorOf[c.key]} dot={false} strokeWidth={2} isAnimationActive={false} />
              ) : null,
            )}
          </LineChart>
        </ResponsiveContainer>
      </div>
    </div>
  );
}
