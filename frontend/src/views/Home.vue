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

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="24">
        <el-card>
          <template #header>
            <div class="card-header">
              <span><el-icon><Fire /></el-icon> 本周热门图书 Top10</span>
              <span class="hot-desc">按本周借阅量 + 综合评分排序</span>
            </div>
          </template>
          
          <el-empty 
            v-if="hotBooks.length === 0 && !hotBooksLoading" 
            description="暂无热门图书数据"
          />
          
          <div v-else class="hot-books-container">
            <div 
              v-for="(book, index) in hotBooks" 
              :key="book.id" 
              class="hot-book-item"
              @click="handleViewBook(book.id)"
            >
              <div class="hot-rank">
                <span 
                  class="rank-number"
                  :class="{ 'top-three': index < 3 }"
                >
                  {{ index + 1 }}
                </span>
              </div>
              <div class="hot-book-info">
                <div class="hot-book-title">{{ book.title }}</div>
                <div class="hot-book-author">{{ book.author }}</div>
              </div>
              <div class="hot-book-stats">
                <div class="stat-item">
                  <el-icon><TrendCharts /></el-icon>
                  <span class="stat-value">{{ book.borrowCount }}</span>
                  <span class="stat-label">次借阅</span>
                </div>
                <div class="stat-item rating">
                  <el-rate 
                    v-model="book.averageRating" 
                    disabled 
                    :max="5" 
                    :size="14"
                    show-score
                    :text-color="'#f59e0b'"
                  />
                </div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog
      v-model="bookDetailVisible"
      title="图书详情"
      width="700px"
      :close-on-click-modal="false"
    >
      <div v-if="selectedBook">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="书名">{{ selectedBook.title }}</el-descriptions-item>
          <el-descriptions-item label="作者">{{ selectedBook.author }}</el-descriptions-item>
          <el-descriptions-item label="总库存">{{ selectedBook.totalQuantity || '-' }}</el-descriptions-item>
          <el-descriptions-item label="可借数量">
            <el-tag :type="(selectedBook.availableQuantity || 0) > 0 ? 'success' : 'danger'">
              {{ selectedBook.availableQuantity || 0 }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="本周借阅量">{{ selectedBook.borrowCount || 0 }} 次</el-descriptions-item>
          <el-descriptions-item label="综合评分">
            <el-rate 
              v-model="selectedBook.averageRating" 
              disabled 
              :max="5" 
              :size="16"
              show-score
              :text-color="'#f59e0b'"
            />
          </el-descriptions-item>
          <el-descriptions-item label="评价数" :span="2">
            {{ selectedBook.reviewCount || 0 }} 条评价
          </el-descriptions-item>
        </el-descriptions>
        
        <el-alert 
          title="前往图书列表页面可查看完整详情和进行借阅操作" 
          type="info" 
          :closable="false"
          style="margin-top: 15px"
        />
      </div>
      <template #footer>
        <el-button @click="bookDetailVisible = false">关闭</el-button>
        <router-link to="/books">
          <el-button type="primary">前往图书列表</el-button>
        </router-link>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getBookList } from '@/api/book'
import { getBorrowList } from '@/api/borrow'
import { getUserList } from '@/api/user'
import { getHotBooks, getBookById } from '@/api/review'

const router = useRouter()

const loading = ref(false)
const hotBooksLoading = ref(false)
const stats = ref({
  totalBooks: 0,
  availableBooks: 0,
  borrowedBooks: 0,
  totalUsers: 0
})
const recentBorrows = ref([])
const hotBooks = ref([])
const bookDetailVisible = ref(false)
const selectedBook = ref(null)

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

const loadHotBooks = async () => {
  hotBooksLoading.value = true
  try {
    const res = await getHotBooks(10)
    if (res.code === 200) {
      hotBooks.value = res.data || []
    }
  } catch (error) {
    console.error('加载热门图书失败:', error)
  } finally {
    hotBooksLoading.value = false
  }
}

const handleViewBook = async (bookId) => {
  try {
    const res = await getBookById(bookId)
    if (res.code === 200) {
      selectedBook.value = res.data
      bookDetailVisible.value = true
    }
  } catch (error) {
    console.error('获取图书详情失败:', error)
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
  loadHotBooks()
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

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.hot-desc {
  font-size: 12px;
  color: #909399;
  font-weight: normal;
}

.hot-books-container {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 15px;
}

.hot-book-item {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 15px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
}

.hot-book-item:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  border-color: #409eff;
}

.hot-rank {
  flex-shrink: 0;
}

.rank-number {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background-color: #f0f2f5;
  color: #909399;
  font-weight: bold;
  font-size: 14px;
}

.rank-number.top-three {
  background: linear-gradient(135deg, #ffd700, #ff8c00);
  color: white;
}

.hot-book-info {
  flex: 1;
  min-width: 0;
}

.hot-book-title {
  font-weight: 600;
  color: #303133;
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.hot-book-author {
  font-size: 12px;
  color: #909399;
}

.hot-book-stats {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: flex-end;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #606266;
}

.stat-value {
  font-weight: 600;
  color: #409eff;
}

.stat-item.rating {
  gap: 6px;
}

@media (max-width: 1200px) {
  .hot-books-container {
    grid-template-columns: 1fr;
  }
}
</style>
