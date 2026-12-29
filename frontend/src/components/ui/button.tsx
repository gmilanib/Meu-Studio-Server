import { Slot } from "@radix-ui/react-slot";
import { cva, type VariantProps } from "class-variance-authority";
import type { ComponentProps } from "react";
const styles = cva(
  "inline-flex items-center justify-center gap-2 rounded-xl font-medium transition-colors disabled:opacity-50",
  {
    variants: {
      variant: {
        default: "primary",
        outline: "outlineBtn",
        ghost: "ghost",
        destructive: "danger",
      },
    },
    defaultVariants: { variant: "default" },
  },
);
export function Button({
  asChild,
  variant,
  className,
  ...props
}: ComponentProps<"button"> &
  VariantProps<typeof styles> & { asChild?: boolean }) {
  const Tag = asChild ? Slot : "button";
  return <Tag className={styles({ variant, className })} {...props} />;
}
