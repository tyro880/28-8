import request from '@/utils/request'

export function submitReview(data) {
  return request({
    url: '/review/submit',
    method: 'post',
    data
  })
}

export function approveReview(id) {
  return request({
    url: `/review/approve/${id}`,
    method: 'put'
  })
}

export function rejectReview(id) {
  return request({
    url: `/review/reject/${id}`,
    method: 'put'
  })
}

export function deleteReview(id) {
  return request({
    url: `/review/${id}`,
    method: 'delete'
  })
}

export function getReviewList(params) {
  return request({
    url: '/review/list',
    method: 'get',
    params
  })
}

export function getBookReviews(bookId, sortBy) {
  return request({
    url: `/review/book/${bookId}`,
    method: 'get',
    params: { sortBy }
  })
}

export function checkCanReview(bookId) {
  return request({
    url: `/review/check/${bookId}`,
    method: 'get'
  })
}

export function getBookRatingStats(bookId) {
  return request({
    url: `/review/stats/${bookId}`,
    method: 'get'
  })
}

export function getHotBooks(limit) {
  return request({
    url: '/review/hot',
    method: 'get',
    params: { limit }
  })
}

export function getReviewById(id) {
  return request({
    url: `/review/${id}`,
    method: 'get'
  })
}
