import { describe, expect, it } from "@jest/globals";

declare const jest: typeof import("@jest/globals").jest;
import { fireEvent, render, screen, waitFor } from "@testing-library/react";

import { DialogDescription } from "@radix-ui/react-dialog";

import { RecordDetailDialog, type DetailTab } from "./RecordDetailDialog";

function HiddenDescription() {
  return (
    <DialogDescription className="sr-only">
      详情弹窗初始标签测试
    </DialogDescription>
  );
}

interface TestRecord {
  id: string;
  title: string;
}

const tabs: DetailTab<TestRecord>[] = [
  {
    key: "basic",
    label: "基本信息",
    fields: [{ label: "标题", key: "title" }],
  },
  {
    key: "runtimeLog",
    label: "运行日志",
    load: jest.fn(async () => <div>日志正文</div>),
  },
];

describe("RecordDetailDialog 初始标签", () => {
  it("未传 initialTab 时保持打开第一个标签", async () => {
    render(
      <RecordDetailDialog
        open
        onOpenChange={jest.fn()}
        title="详情"
        banner={false}
        record={{ id: "1", title: "任务一" }}
        variant="tabs"
        tabs={tabs}
        status={<HiddenDescription />}
      />,
    );

    await waitFor(() => {
      expect(
        screen
          .getByRole("tab", { name: "基本信息" })
          .getAttribute("aria-selected"),
      ).toBe("true");
    });
    expect(
      screen
        .getByRole("tab", { name: "运行日志" })
        .getAttribute("aria-selected"),
    ).toBe("false");
  });

  it("传入 initialTab 时直接打开指定标签并触发懒加载", async () => {
    render(
      <RecordDetailDialog
        open
        onOpenChange={jest.fn()}
        title="详情"
        banner={false}
        record={{ id: "1", title: "任务一" }}
        variant="tabs"
        tabs={tabs}
        status={<HiddenDescription />}
        initialTab="runtimeLog"
      />,
    );

    await waitFor(() => {
      expect(
        screen
          .getByRole("tab", { name: "运行日志" })
          .getAttribute("aria-selected"),
      ).toBe("true");
      expect(screen.getByText("日志正文")).toBeTruthy();
    });
    expect(tabs[1].load).toHaveBeenCalledWith({ id: "1", title: "任务一" });
  });

  it("传入不存在的 initialTab 时回退到第一个标签", async () => {
    render(
      <RecordDetailDialog
        open
        onOpenChange={jest.fn()}
        title="详情"
        banner={false}
        record={{ id: "1", title: "任务一" }}
        variant="tabs"
        tabs={tabs}
        status={<HiddenDescription />}
        initialTab="missing"
      />,
    );

    await waitFor(() => {
      expect(
        screen
          .getByRole("tab", { name: "基本信息" })
          .getAttribute("aria-selected"),
      ).toBe("true");
    });
  });

  it("仍可手动切换到其他标签", async () => {
    render(
      <RecordDetailDialog
        open
        onOpenChange={jest.fn()}
        title="详情"
        banner={false}
        record={{ id: "1", title: "任务一" }}
        variant="tabs"
        tabs={tabs}
        status={<HiddenDescription />}
        initialTab="runtimeLog"
      />,
    );

    fireEvent.click(screen.getByRole("tab", { name: "基本信息" }));
    await waitFor(() => {
      expect(
        screen
          .getByRole("tab", { name: "基本信息" })
          .getAttribute("aria-selected"),
      ).toBe("true");
      expect(screen.getByText("任务一")).toBeTruthy();
    });
  });
});
