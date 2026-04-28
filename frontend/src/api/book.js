import request from '@/utils/request'

export function getBookList(params) {
  return request({
    url: '/book/list',
    method: 'get',
    params
  })
}

export function searchBooks(params) {
  return request({
    url: '/book/search',
    method: 'get',
    params
  })
}

export function getAvailableBooks() {
  return request({
    url: '/book/available',
    method: 'get'
  })
}

export function getBookById(id) {
  return request({
    url: `/book/${id}`,
    method: 'get'
  })
}

export function addBook(data) {
  return request({
    url: '/book/add',
    method: 'post',
    data
  })
}

export function updateBook(data) {
  return request({
    url: '/book/update',
    method: 'put',
    data
  })
}

export function deleteBook(id) {
  return request({
    url: `/book/${id}`,
    method: 'delete'
  })
}

export function updateBookStatus(id, status) {
  return request({
    url: `/book/status/${id}`,
    method: 'put',
    params: { status }
  })
}
