<template>
  <div class="review-manage-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>评论审核</span>
          <el-tabs v-model="activeTab" type="card" @tab-change="handleTabChange">
            <el-tab-pane label="待审核" name="pending" />
            <el-tab-pane label="已通过" name="approved" />
            <el-tab-pane label="已屏蔽" name="rejected" />
          </el-tabs>
        </div>
      </template>

      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="关键词">
          <el-input
            v-model="searchForm.keyword"
            placeholder="用户名/书名"
            clearable
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
          <el-button @click="handleReset">
            <el-icon><Refresh /></el-icon>
            重置
          </el-button>
        </el-form-item>
      </el-form>

      <el-table :data="reviews" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column label="用户" width="150">
          <template #default="{ row }">
            <div class="user-info">
              <el-avatar :size="32" class="user-avatar">
                {{ row.userName ? row.userName.charAt(0) : row.username?.charAt(0) || 'U' }}
              </el-avatar>
              <span class="user-name">{{ row.userName || row.username }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="图书" min-width="180">
          <template #default="{ row }">
            <div>
              <div class="book-title">{{ row.bookTitle }}</div>
              <div class="book-author">{{ row.bookAuthor }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="评分" width="120" align="center">
          <template #default="{ row }">
            <el-rate v-model="row.rating" disabled :max="5" :size="14" />
          </template>
        </el-table-column>
        <el-table-column label="评论" min-width="200">
          <template #default="{ row }">
            <div class="comment-text">
              {{ row.comment || '（无文字评论）' }}
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="提交时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'pending'">
              <el-button type="success" size="small" @click="handleApprove(row)">
                通过
              </el-button>
              <el-button type="warning" size="small" @click="handleReject(row)">
                屏蔽
              </el-button>
            </template>
            <el-button type="danger" size="small" @click="handleDelete(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="pagination.pageNum"
        v-model:page-size="pagination.pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="pagination.total"
        layout="total, sizes, prev, pager, next, jumper"
        style="margin-top: 20px; justify-content: flex-end"
        @size-change="loadReviews"
        @current-change="loadReviews"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getReviewList, approveReview, rejectReview, deleteReview } from '@/api/review'

const loading = ref(false)
const reviews = ref([])
const activeTab = ref('pending')

const searchForm = reactive({
  keyword: ''
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

const loadReviews = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
      status: activeTab.value
    }
    
    const res = await getReviewList(params)
    if (res.code === 200) {
      const allReviews = res.data.records || []
      
      if (searchForm.keyword) {
        const keyword = searchForm.keyword.toLowerCase()
        reviews.value = allReviews.filter(r => {
          const userName = (r.userName || r.username || '').toLowerCase()
          const bookTitle = (r.bookTitle || '').toLowerCase()
          return userName.includes(keyword) || bookTitle.includes(keyword)
        })
        pagination.total = reviews.value.length
      } else {
        reviews.value = allReviews
        pagination.total = res.data.total || 0
      }
    }
  } catch (error) {
    console.error('加载评论列表失败:', error)
  } finally {
    loading.value = false
  }
}

const handleTabChange = () => {
  pagination.pageNum = 1
  loadReviews()
}

const handleSearch = () => {
  pagination.pageNum = 1
  loadReviews()
}

const handleReset = () => {
  searchForm.keyword = ''
  handleSearch()
}

const handleApprove = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要通过这条评论吗？通过后将在前台显示。`,
      '确认通过',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'success'
      }
    )

    const res = await approveReview(row.id)
    if (res.code === 200) {
      ElMessage.success('评论已通过')
      loadReviews()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('操作失败:', error)
    }
  }
}

const handleReject = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要屏蔽这条评论吗？屏蔽后将不会在前台显示。`,
      '确认屏蔽',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    const res = await rejectReview(row.id)
    if (res.code === 200) {
      ElMessage.success('评论已屏蔽')
      loadReviews()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('操作失败:', error)
    }
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除这条评论吗？此操作不可恢复。`,
      '警告',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    const res = await deleteReview(row.id)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      loadReviews()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
    }
  }
}

const getStatusType = (status) => {
  const types = {
    pending: 'warning',
    approved: 'success',
    rejected: 'danger'
  }
  return types[status] || 'info'
}

const getStatusText = (status) => {
  const texts = {
    pending: '待审核',
    approved: '已通过',
    rejected: '已屏蔽'
  }
  return texts[status] || status
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN')
}

onMounted(() => {
  loadReviews()
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.search-form {
  margin-bottom: 20px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-avatar {
  background-color: #409eff;
  color: white;
}

.user-name {
  font-weight: 500;
}

.book-title {
  font-weight: 500;
  color: #303133;
}

.book-author {
  font-size: 12px;
  color: #909399;
}

.comment-text {
  color: #606266;
  line-height: 1.5;
  max-height: 60px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
</style>
