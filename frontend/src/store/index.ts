import { create } from "zustand";
export const useUI = create(() => ({
  consented: false,
  initialized: false,
  theme: "system",
  size: 100,
  collapsed: false,
  drawer: false,
}));
