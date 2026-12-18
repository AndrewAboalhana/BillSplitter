// Split Admin — Vite config. `base` comes from VITE_BASE (e.g. "/BillSplitter/" on GitHub Pages).
// Created by Andrew Abo Alhana — AA
import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({ plugins: [react()], base: process.env.VITE_BASE ?? "/" });
