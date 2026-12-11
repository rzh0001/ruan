import { describe, expect, it, jest } from "@jest/globals"
import * as React from "react"
import { render, screen, fireEvent } from "@testing-library/react"
import {
  SelectClear,
  SelectClearTrigger,
  SelectClearValue,
} from "./select-clear"

const renderTrigger = (props: {
  disabled?: boolean
  hasValue?: boolean
  onClear?: () => void
}) =>
  render(
    <SelectClear value="a" onValueChange={() => {}} disabled={props.disabled}>
      <SelectClearTrigger hasValue={props.hasValue} onClear={props.onClear}>
        <SelectClearValue placeholder="请选择" />
      </SelectClearTrigger>
    </SelectClear>
  )

describe("SelectClearTrigger clear button", () => {
  it("shows the clear button when enabled with a value and calls onClear", () => {
    const onClear = jest.fn()
    renderTrigger({ hasValue: true, onClear })

    const clear = screen.getByRole("button", { name: "清除选择" })
    fireEvent.click(clear)
    expect(onClear).toHaveBeenCalledTimes(1)
  })

  it("does not show the clear button when the root is disabled", () => {
    const onClear = jest.fn()
    renderTrigger({ disabled: true, hasValue: true, onClear })

    expect(screen.queryByRole("button", { name: "清除选择" })).toBeNull()
  })

  it("does not show the clear button when there is no value", () => {
    const onClear = jest.fn()
    renderTrigger({ hasValue: false, onClear })

    expect(screen.queryByRole("button", { name: "清除选择" })).toBeNull()
  })

  it("does not show the clear button when onClear is not provided", () => {
    renderTrigger({ hasValue: true })

    expect(screen.queryByRole("button", { name: "清除选择" })).toBeNull()
  })
})
