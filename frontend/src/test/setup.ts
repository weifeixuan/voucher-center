import '@testing-library/jest-dom/vitest';

// jsdom 没有浏览器的 matchMedia，Ant Design 的响应式布局依赖它，测试里补一个固定返回“未命中”的实现
Object.defineProperty(window, 'matchMedia', {
  writable: true,
  value: (query: string) => ({
    matches: false,
    media: query,
    onchange: null,
    addListener: () => {},
    removeListener: () => {},
    addEventListener: () => {},
    removeEventListener: () => {},
    dispatchEvent: () => false,
  }),
});
