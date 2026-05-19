export function formatCurrency(value: number) {
  return `¥${value.toFixed(0)}`
}

export function formatDuration(minutes: number) {
  if (minutes < 60) {
    return `${minutes} 分钟`
  }

  const hours = Math.floor(minutes / 60)
  const remain = minutes % 60

  return remain ? `${hours} 小时 ${remain} 分钟` : `${hours} 小时`
}

export function formatDateLabel(value: string) {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return value
  }

  const month = `${date.getMonth() + 1}`.padStart(2, '0')
  const day = `${date.getDate()}`.padStart(2, '0')
  return `${month}-${day}`
}

export function shortTime(value: string) {
  return value.slice(0, 5)
}
