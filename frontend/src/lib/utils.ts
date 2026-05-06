import { type ClassValue, clsx } from "clsx";
import { twMerge } from "tailwind-merge";

/**
 * Helper standard di shadcn/ui: combina più class string e dedup-merga
 * le utility Tailwind in conflitto (es. "px-2" + "px-4" → "px-4").
 */
export function cn(...inputs: ClassValue[]): string {
  return twMerge(clsx(inputs));
}
