export const logger = {
  info(message: string, data?: unknown): void {
    if (data === undefined) {
      console.log(`[INFO] ${message}`);
      return;
    }
    console.log(`[INFO] ${message}`, data);
  },
  error(message: string, data?: unknown): void {
    if (data === undefined) {
      console.error(`[ERROR] ${message}`);
      return;
    }
    console.error(`[ERROR] ${message}`, data);
  }
};

