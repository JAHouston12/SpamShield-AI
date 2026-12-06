"use client";

import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";

import { ChartTooltip } from "@/components/charts/chart-tooltip";
import { AXIS_PROPS, COLORS } from "@/components/charts/theme";

interface Row {
  key: string;
  name: string;
  train: number;
  test: number;
  gap: number;
}

export function TrainTestChart({ rows }: { rows: Row[] }) {
  const data = rows.map((r) => ({
    label: r.name.replace("Neural Network", "MLP").replace("Neighbors", "NN").replace("Support Vector Machine", "SVM").replace("Gradient Boosting", "GB").replace("Decision Tree", "DT").replace("Logistic Regression", "LR").replace("Random Forest", "RF").replace("Naive Bayes", "NB").replace("AdaBoost", "ADA").replace("XGBoost", "XGB"),
    train: Number((r.train * 100).toFixed(2)),
    test: Number((r.test * 100).toFixed(2)),
  }));

  return (
    <div style={{ height: 340 }} role="img" aria-label="Training versus testing F1 for all models">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 8, right: 12, left: 0, bottom: 8 }}>
          <CartesianGrid stroke={COLORS.grid} strokeDasharray="3 3" />
          <XAxis dataKey="label" {...AXIS_PROPS} interval={0} angle={-30} textAnchor="end" height={60} tick={{ fontSize: 10 }} />
          <YAxis domain={[85, 100]} {...AXIS_PROPS} tickFormatter={(v: number) => `${v}%`} />
          <Tooltip content={<ChartTooltip formatter={(v) => `${Number(v).toFixed(2)}%`} />} />
          <Legend />
          <Bar dataKey="train" name="Train F1" fill={COLORS.muted ?? "#94a3b8"} radius={[3, 3, 0, 0]} />
          <Bar dataKey="test" name="Test F1" fill={COLORS.primary} radius={[3, 3, 0, 0]} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
