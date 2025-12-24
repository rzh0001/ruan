'use client'

import * as React from 'react'
import { cn } from '@/lib/utils'

interface ResizablePanelGroupProps extends React.HTMLAttributes<HTMLDivElement> {
  direction: 'horizontal' | 'vertical'
}

interface ResizablePanelProps extends React.HTMLAttributes<HTMLDivElement> {
  defaultSize?: number
  minSize?: number
  maxSize?: number
}

interface ResizableHandleProps extends React.HTMLAttributes<HTMLDivElement> {}

const ResizablePanelGroup = React.forwardRef<HTMLDivElement, ResizablePanelGroupProps>(
  ({ className, direction, ...props }, ref) => {
    return (
      <div
        ref={ref}
        className={cn(
          'flex h-full',
          direction === 'horizontal' ? 'flex-row' : 'flex-col',
          className
        )}
        {...props}
      />
    )
  }
)
ResizablePanelGroup.displayName = 'ResizablePanelGroup'

const ResizablePanel = React.forwardRef<HTMLDivElement, ResizablePanelProps>(
  ({ className, defaultSize, minSize, maxSize, style, ...props }, ref) => {
    const flexBasis = defaultSize ? `${defaultSize}%` : 'auto'
    
    return (
      <div
        ref={ref}
        className={cn('flex-shrink-0 overflow-hidden', className)}
        style={{
          flexBasis,
          minWidth: minSize ? `${minSize}%` : undefined,
          maxWidth: maxSize ? `${maxSize}%` : undefined,
          ...style,
        }}
        {...props}
      />
    )
  }
)
ResizablePanel.displayName = 'ResizablePanel'

const ResizableHandle = React.forwardRef<HTMLDivElement, ResizableHandleProps>(
  ({ className, ...props }, ref) => {
    return (
      <div
        ref={ref}
        className={cn(
          'relative flex w-2 items-center justify-center bg-gray-200 hover:bg-gray-300 transition-colors cursor-col-resize flex-shrink-0',
          'after:absolute after:inset-y-0 after:left-1/2 after:w-4 after:-translate-x-1/2',
          'focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-blue-500 focus-visible:ring-offset-1',
          className
        )}
        {...props}
      >
        <div className="z-10 flex h-8 w-1 items-center justify-center rounded-sm bg-gray-400">
          <div className="flex flex-col space-y-0.5">
            <div className="w-0.5 h-0.5 bg-gray-600 rounded-full"></div>
            <div className="w-0.5 h-0.5 bg-gray-600 rounded-full"></div>
            <div className="w-0.5 h-0.5 bg-gray-600 rounded-full"></div>
          </div>
        </div>
      </div>
    )
  }
)
ResizableHandle.displayName = 'ResizableHandle'

export { ResizablePanelGroup, ResizablePanel, ResizableHandle }