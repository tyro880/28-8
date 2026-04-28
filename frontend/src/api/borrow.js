import request from '@/utils/request'

export function borrowBook(bookId) {
  return request({
    url: '/borrow/borrow',
    method: 'post',
    data: { bookId }
  })
}

export function returnBook(recordId) {
  return request({
    url: `/borrow/return/${recordId}`,
    method: 'post'
  })
}

export function getBorrowList(params) {
  return request({
    url: '/borrow/list',
    method: 'get',
    params
  })
}

export function getMyBorrowRecords(status) {
  return request({
    url: '/borrow/my',
    method: 'get',
    params: { status }
  })
}

export function getBorrowRecordById(id) {
  return request({
    url: `/borrow/${id}`,
    method: 'get'
  })
}

export function checkCanBorrow(bookId) {
  return request({
    url: `/borrow/check/${bookId}`,
    method: 'get'
  })
}

export function getActiveBorrowCount() {
  return request({
    url: '/borrow/active-count',
    method: 'get'
  })
}

export function getOverdueRecords() {
  return request({
    url: '/borrow/overdue',
    method: 'get'
  })
}
