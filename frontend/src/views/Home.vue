<template>
  <div class="home-container">
    <el-row :gutter="20" class="stats-row">
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-value">{{ stats.totalBooks }}</div>
              <div class="stat-label">图书总数</div>
            </div>
            <div class="stat-icon books">
              <el-icon :size="40"><Reading /></el-icon>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-value">{{ stats.availableBooks }}</div>
              <div class="stat-label">可借图书</div>
            </div>
            <div class="stat-icon available">
              <el-icon :size="40"><CircleCheck /></el-icon>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-value">{{ stats.borrowedBooks }}</div>
              <div class="stat-label">已借图书</div>
            </div>
            <div class="stat-icon borrowed">
              <el-icon :size="40"><Document /></el-icon>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-value">{{ stats.totalUsers }}</div>
              <div class="stat-label">注册用户</div>
            </div>
            <div class="stat-icon users">
              <el-icon :size="40"><User /></el-icon>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="16">
        <el-card>
          <template #header>
            <span>最近借阅记录</span>
          </template>
          <el-table :data="recentBorrows" v-loading="loading" stripe>
            <el-table-column prop="bookTitle" label="书名" min-width="180" />
            <el-table-column prop="bookAuthor" label="作者" width="120" />
            <el-table-column prop="username" label="借阅人" width="120" />
            <el-table-column prop="borrowDate" label="借阅日期" width="120" />
            <el-table-column prop="dueDate" label="应还日期" width="120" />
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="getStatusType(row.status)" size="small">
                  {{ getStatusText(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <template #header>
            <span>快捷操作</span>
          </template>
          <div class="quick-actions">
            <router-link to="/books">
              <el-button type="primary" size="large" style="width: 100%; margin-bottom: 15px">
                <el-icon><Search /></el-icon>
                浏览图书
              </el-button>
            </router-link>
            <router-link to="/borrow-manage">
              <el-button type="success" size="large" style="width: 100%; margin-bottom: 15px">
                <el-icon><Document /></el-icon>
                我的借阅
              </el-button>
            </router-link>
            <router-link to="/profile">
              <el-button type="warning" size="large" style="width: 100%">
                <el-icon><User /></el-icon>
                个人中心
              </el-button>
            </router-link>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getBookList } from '@/api/book'
import { getBorrowList } from '@/api/borrow'
import { getUserList } from '@/api/user'

const loading = ref(false)
const stats = ref({
  totalBooks: 0,
  availableBooks: 0,
  borrowedBooks: 0,
  totalUsers: 0
})
const recentBorrows = ref([])

const loadStats = async () => {
  try {
    const [bookRes, borrowRes, userRes] = await Promise.all([
      getBookList({ pageNum: 1, pageSize: 1000 }),
      getBorrowList({ pageNum: 1, pageSize: 100, status: 'borrowed' }),
      getUserList({ pageNum: 1, pageSize: 1000 })
    ])

    if (bookRes.code === 200) {
      const books = bookRes.data.records || []
      stats.value.totalBooks = books.reduce((sum, b) => sum + (b.totalQuantity || 0), 0)
      stats.value.availableBooks = books.reduce((sum, b) => sum + (b.availableQuantity || 0), 0)
    }

    if (borrowRes.code === 200) {
      stats.value.borrowedBooks = borrowRes.data.total || 0
    }

    if (userRes.code === 200) {
      stats.value.totalUsers = userRes.data.total || 0
    }
  } catch (error) {
    console.error('加载统计数据失败:', error)
  }
}

const loadRecentBorrows = async () => {
  loading.value = true
  try {
    const res = await getBorrowList({ pageNum: 1, pageSize: 10 })
    if (res.code === 200) {
      recentBorrows.value = res.data.records || []
    }
  } catch (error) {
    console.error('加载借阅记录失败:', error)
  } finally {
    loading.value = false
  }
}

const getStatusType = (status) => {
  const types = {
    borrowed: 'warning',
    returned: 'success',
    overdue: 'danger'
  }
  return types[status] || 'info'
}

const getStatusText = (status) => {
  const texts = {
    borrowed: '借阅中',
    returned: '已归还',
    overdue: '已逾期'
  }
  return texts[status] || status
}

onMounted(() => {
  loadStats()
  loadRecentBorrows()
})
</script>

<style scoped>
.stats-row {
  margin-bottom: 20px;
}

.stat-card {
  cursor: pointer;
  transition: transform 0.3s, box-shadow 0.3s;
}

.stat-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 10px 20px rgba(0, 0, 0, 0.1);
}

.stat-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.stat-info {
  text-align: left;
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
  color: #303133;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-top: 5px;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.stat-icon.books {
  background-color: #409eff20;
  color: #409eff;
}

.stat-icon.available {
  background-color: #67c23a20;
  color: #67c23a;
}

.stat-icon.borrowed {
  background-color: #e6a23c20;
  color: #e6a23c;
}

.stat-icon.users {
  background-color: #f56c6c20;
  color: #f56c6c;
}

.quick-actions {
  padding: 10px 0;
}
</style>
