/**
 * 审核常量
 */
export const PIC_REVIEW_STATUS_ENUM = {
  REVIEWING: 0,
  PASS: 1,
  REJECT: 2,
  RETURN: 3,
}

export const PIC_REVIEW_STATUS_MAP: Record<number, string> = {
  0: '待审核',
  1: '通过',
  2: '拒绝',
  3: '退回修改',
}
// 审核状态选项
export const PIC_REVIEW_STATUS_OPTIONS = Object.keys(PIC_REVIEW_STATUS_MAP).map((key) => {
  return {
    label: PIC_REVIEW_STATUS_MAP[Number(key)],
    value: Number(key),
  }
})

/**
 * 图片编辑消息类型枚举
 */
export const PICTURE_EDIT_MESSAGE_TYPE_ENUM = {
  INFO: 'INFO',
  ERROR: 'ERROR',
  ENTER_EDIT: 'ENTER_EDIT',
  EXIT_EDIT: 'EXIT_EDIT',
  EDIT_ACTION: 'EDIT_ACTION',
  SAVE: 'SAVE',
} as const

/**
 * 图片编辑操作枚举
 */
export const PICTURE_EDIT_ACTION_ENUM = {
  ZOOM_IN: 'ZOOM_IN',
  ZOOM_OUT: 'ZOOM_OUT',
  ROTATE_LEFT: 'ROTATE_LEFT',
  ROTATE_RIGHT: 'ROTATE_RIGHT',
} as const

/** 提交记录状态 */
export const PICTURE_SUBMISSION_STATUS_MAP: Record<number, string> = {
  0: '待审核',
  1: '通过',
  2: '拒绝',
  3: '已被新提交替代',
  4: '退回修改',
}

export const PICTURE_RISK_LEVEL_ENUM = {
  LOW: 'LOW',
  MEDIUM: 'MEDIUM',
  HIGH: 'HIGH',
  UNKNOWN: 'UNKNOWN',
} as const

export const PICTURE_RISK_LEVEL_MAP: Record<string, string> = {
  LOW: '低风险',
  MEDIUM: '疑似风险',
  HIGH: '高风险',
  UNKNOWN: '未检测',
}

export const PICTURE_DETECTION_STATUS_MAP: Record<number, string> = {
  0: '未检测',
  1: '检测成功',
  2: '检测失败',
}
