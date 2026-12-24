export const setups = ['paper', 'fabric', 'singleplayer'] as const;

export type Setup = (typeof setups)[number];
