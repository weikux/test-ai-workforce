/// <reference types="vitest/globals" />
import "@testing-library/jest-dom/vitest";
import { cleanup } from "@testing-library/react";

// 每个用例结束后卸载组件，避免 DOM 在用例之间串扰
afterEach(() => {
  cleanup();
});

// jsdom does not implement the native dialog lifecycle. Browser tests cover focus and modality.
if (!HTMLDialogElement.prototype.showModal) {
  HTMLDialogElement.prototype.showModal = function () {
    this.open = true;
  };
  HTMLDialogElement.prototype.close = function () {
    this.open = false;
  };
}
