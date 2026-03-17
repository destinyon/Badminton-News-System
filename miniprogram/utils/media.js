const MB = 1024 * 1024

const LIMITS = {
  maxMediaCount: 9,
  coverImageMaxBytes: 5 * MB,
  submissionImageTotalBytes: 20 * MB,
  commentImageTotalBytes: 9 * MB
}

function formatFileSize(bytes = 0) {
  const value = Number(bytes || 0)
  if (value <= 0) {
    return '0MB'
  }

  if (value >= MB) {
    return `${(value / MB).toFixed(1)}MB`
  }

  return `${(value / 1024).toFixed(1)}KB`
}

function sumImageSize(items = []) {
  return items.reduce((total, item) => {
    if (!item || item.type !== 'image') {
      return total
    }
    return total + Number(item.sizeBytes || 0)
  }, 0)
}

function buildLimitText(currentBytes, limitBytes) {
  return `${formatFileSize(currentBytes)} / ${formatFileSize(limitBytes)}`
}

module.exports = {
  LIMITS,
  formatFileSize,
  sumImageSize,
  buildLimitText
}