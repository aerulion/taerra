export const coordinate = (text) => (/^-?\d+$/.test(text.trim()) ? Number(text) : null);

export function parsePosition(x, y, z) {
    const position = {x: coordinate(x), y: coordinate(y), z: coordinate(z)};
    return position.x === null || position.z === null || (position.y === null && y.trim()) ? null : position;
}
