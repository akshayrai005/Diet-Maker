export type Category = 'talk' | 'body' | 'work' | 'people' | 'mind' | 'respect';

export interface Task {
  category: Category;
  title: string;
  steps: string[];
  /** The smallest version, for a hard day. Doing this still counts. */
  minimum: string;
  why: string;
}

/** [title, steps, hard-day minimum, why it works] */
export type Row = [string, string[], string, string];

export const rows = (category: Category, r: Row[]): Task[] =>
  r.map(([title, steps, minimum, why]) => ({ category, title, steps, minimum, why }));
