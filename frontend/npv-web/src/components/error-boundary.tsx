import { Component, ReactNode } from "react";
import { ErrorPage } from "../pages/error/error";
export class ErrorBoundary extends Component<{ children: ReactNode }, { failed: boolean }> {
  state = { failed: false };
  static getDerivedStateFromError() { return { failed: true }; }
  render() { return this.state.failed ? <ErrorPage /> : this.props.children; }
}
