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

export function getMyBorrowRecords(params) {
  return request({
    url: '/borrow/my',
    method: 'get',
    params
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

export function reserveBook(bookId) {
  return request({
    url: '/borrow/reserve',
    method: 'post',
    data: { bookId }
  })
}

export function cancelReservation(recordId) {
  return request({
    url: `/borrow/cancel-reservation/${recordId}`,
    method: 'post'
  })
}

export function adminCancelReservation(recordId) {
  return request({
    url: `/borrow/admin-cancel-reservation/${recordId}`,
    method: 'post'
  })
}

export function getReservationQueue(bookId) {
  return request({
    url: `/borrow/reservation-queue/${bookId}`,
    method: 'get'
  })
}

export function getMyReservations() {
  return request({
    url: '/borrow/my-reservations',
    method: 'get'
  })
}

export function checkCanReserve(bookId) {
  return request({
    url: `/borrow/check-reserve/${bookId}`,
    method: 'get'
  })
}

export function borrowReservedBook(recordId) {
  return request({
    url: `/borrow/borrow-reserved/${recordId}`,
    method: 'post'
  })
}
