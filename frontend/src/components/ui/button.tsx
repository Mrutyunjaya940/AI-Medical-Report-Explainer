import { cva, type VariantProps } from "class-variance-authority";
import { twMerge } from "tailwind-merge";
import type { ComponentProps } from "react";
const buttonVariants = cva(
  "btn inline-flex items-center justify-center gap-2 rounded-xl font-semibold transition disabled:opacity-50",
  {
    variants: {
      variant: { default: "primary", outline: "outlineBtn", ghost: "ghost" },
    },
    defaultVariants: { variant: "default" },
  },
);
export function Button({
  variant,
  className,
  ...props
}: ComponentProps<"button"> & VariantProps<typeof buttonVariants>) {
  return (
    <button
      className={twMerge(buttonVariants({ variant }), className)}
      {...props}
    />
  );
}
