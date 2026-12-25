import { Component } from 'react'
import Button from './Button'

export default class ErrorBoundary extends Component {
  state = { failed: false }
  static getDerivedStateFromError() { return { failed: true } }
  render() {
    if (!this.state.failed) return this.props.children
    return <main className="grid min-h-screen place-content-center gap-5 p-8 text-center">
      <h1>VeriPay couldn't load this view</h1>
      <p>Check your transactions before retrying a payment.</p>
      <Button onClick={() => location.assign('/')}>Return to dashboard</Button>
    </main>
  }
}
