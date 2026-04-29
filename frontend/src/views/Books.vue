<template>
  <div class="books-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>图书列表</span>
          <div class="search-box">
            <el-select
              v-model="searchForm.categoryId"
              placeholder="选择分类"
              clearable
              style="width: 150px; margin-right: 10px"
            >
              <el-option
                v-for="cat in categories"
                :key="cat.id"
                :label="cat.name"
                :value="cat.id"
              />
            </el-select>
            <el-input
              v-model="searchForm.keyword"
              placeholder="搜索书名或作者"
              prefix-icon="Search"
              style="width: 250px; margin-right: 10px"
              @keyup.enter="handleSearch"
            />
            <el-button type="primary" @click="handleSearch">
              <el-icon><Search /></el-icon>
              搜索
            </el-button>
          </div>
        </div>
      </template>

      <el-table :data="books" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="title" label="书名" min-width="200" />
        <el-table-column prop="author" label="作者" width="120" />
        <el-table-column prop="isbn" label="ISBN" width="150" />
        <el-table-column prop="publisher" label="出版社" width="150" />
        <el-table-column prop="categoryName" label="分类" width="100" />
        <el-table-column prop="totalQuantity" label="总库存" width="80" align="center" />
        <el-table-column prop="availableQuantity" label="可借" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.availableQuantity > 0 ? 'success' : 'danger'" size="small">
              {{ row.availableQuantity }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="handleViewDetail(row)">
              详情
            </el-button>
            <el-button
              v-if="row.availableQuantity > 0"
              type="success"
              size="small"
              @click="handleBorrow(row)"
            >
              借阅
            </el-button>
            <el-button
              v-else
              type="warning"
              size="small"
              @click="handleReserve(row)"
            >
              预约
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
        @size-change="loadBooks"
        @current-change="loadBooks"
      />
    </el-card>

    <el-dialog
      v-model="detailVisible"
      title="图书详情"
      width="700px"
      :close-on-click-modal="false"
    >
      <div v-if="currentBook">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="书名">{{ currentBook.title }}</el-descriptions-item>
          <el-descriptions-item label="作者">{{ currentBook.author }}</el-descriptions-item>
          <el-descriptions-item label="ISBN">{{ currentBook.isbn }}</el-descriptions-item>
          <el-descriptions-item label="出版社">{{ currentBook.publisher }}</el-descriptions-item>
          <el-descriptions-item label="出版日期">{{ currentBook.publishDate }}</el-descriptions-item>
          <el-descriptions-item label="分类">{{ currentBook.categoryName }}</el-descriptions-item>
          <el-descriptions-item label="总库存">{{ currentBook.totalQuantity }}</el-descriptions-item>
          <el-descriptions-item label="可借数量">
            <el-tag :type="currentBook.availableQuantity > 0 ? 'success' : 'danger'">
              {{ currentBook.availableQuantity }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="存放位置">{{ currentBook.location }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="currentBook.status === 1 ? 'success' : 'danger'">
              {{ currentBook.status === 1 ? '正常' : '下架' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="描述" :span="2">
            {{ currentBook.description || '暂无描述' }}
          </el-descriptions-item>
        </el-descriptions>

        <div class="rating-summary" v-if="ratingStats">
          <div class="rating-info">
            <span class="rating-label">平均评分：</span>
            <el-rate 
              v-model="ratingStats.averageRating" 
              disabled 
              show-text 
              :text-color="'#f59e0b'"
              :texts="['0', '2.0', '2.5', '3.5', '4.5', '5.0']"
            />
            <span class="review-count">
              ({{ ratingStats.reviewCount }} 条评价)
            </span>
          </div>
        </div>

        <el-divider content-position="left">
          <span class="divider-title">读者评论</span>
        </el-divider>

        <div class="review-section">
          <div class="review-sort">
            <el-radio-group v-model="reviewSortBy" size="small" @change="loadReviews">
              <el-radio-button value="createTime">最新</el-radio-button>
              <el-radio-button value="rating">最高评分</el-radio-button>
            </el-radio-group>
          </div>

          <el-empty v-if="reviews.length === 0 && !reviewsLoading" description="暂无评论">
            <el-button type="primary" @click="openReviewForm" v-if="canReview">
              发表第一条评论
            </el-button>
          </el-empty>

          <div v-else class="review-list">
            <div v-for="review in reviews" :key="review.id" class="review-item">
              <div class="review-header">
                <div class="review-user">
                  <el-avatar :size="32" class="user-avatar">
                    {{ review.userName ? review.userName.charAt(0) : review.username?.charAt(0) || 'U' }}
                  </el-avatar>
                  <span class="user-name">{{ review.userName || review.username }}</span>
                </div>
                <div class="review-rating-time">
                  <el-rate v-model="review.rating" disabled :max="5" :size="14" />
                  <span class="review-time">{{ formatDate(review.createTime) }}</span>
                </div>
              </div>
              <div class="review-content" v-if="review.comment">
                {{ review.comment }}
              </div>
            </div>
          </div>

          <el-button 
            type="primary" 
            plain 
            style="margin-top: 15px; width: 100%" 
            @click="openReviewForm"
            v-if="canReview && !hasPendingReview"
          >
            <el-icon><Edit /></el-icon>
            发表评论
          </el-button>
          
          <el-alert 
            v-else-if="hasPendingReview" 
            title="评论已提交，等待审核" 
            type="warning" 
            :closable="false"
            style="margin-top: 15px"
          />
          
          <el-alert 
            v-else-if="!canReview && canReviewChecked" 
            title="您需要先借阅并归还此书才能发表评论" 
            type="info" 
            :closable="false"
            style="margin-top: 15px"
          />
        </div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button
          v-if="currentBook && currentBook.availableQuantity > 0"
          type="success"
          @click="handleBorrow(currentBook); detailVisible = false"
        >
          借阅此书
        </el-button>
        <el-button
          v-else-if="currentBook && currentBook.availableQuantity <= 0"
          type="warning"
          @click="handleReserve(currentBook); detailVisible = false"
        >
          预约此书
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="reviewFormVisible"
      title="发表评论"
      width="500px"
    >
      <el-form :model="reviewForm" label-width="80px">
        <el-form-item label="评分" required>
          <el-rate v-model="reviewForm.rating" :max="5" show-text />
        </el-form-item>
        <el-form-item label="评论">
          <el-input
            v-model="reviewForm.comment"
            type="textarea"
            :rows="4"
            placeholder="请输入您的评论（选填）"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewFormVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReview" :loading="submitting">
          提交评论
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getBookList, getBookById } from '@/api/book'
import { getAllCategories } from '@/api/category'
import { borrowBook, checkCanBorrow, reserveBook, checkCanReserve } from '@/api/borrow'
import { 
  getBookReviews, 
  checkCanReview as checkCanReviewApi, 
  getBookRatingStats, 
  submitReview as submitReviewApi 
} from '@/api/review'
import { useUserStore from '@/store/user'

const userStore = useUserStore()
const isLoggedIn = computed(() => userStore.isLoggedIn)

const loading = ref(false)
const books = ref([])
const categories = ref([])
const detailVisible = ref(false)
const currentBook = ref(null)
const reviewsLoading = ref(false)
const reviews = ref([])
const reviewSortBy = ref('createTime')
const ratingStats = ref(null)
const canReview = ref(false)
const canReviewChecked = ref(false)

const reviewFormVisible = ref(false)
const submitting = ref(false)
const hasPendingReview = ref(false)
const reviewForm = reactive({
  rating: null,
  comment: ''
})

const searchForm = reactive({
  keyword: '',
  categoryId: null
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

const loadCategories = async () => {
  try {
    const res = await getAllCategories()
    if (res.code === 200) {
      categories.value = res.data || []
    }
  } catch (error) {
    console.error('加载分类失败:', error)
  }
}

const loadBooks = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
      status: 1
    }
    if (searchForm.keyword) {
      params.keyword = searchForm.keyword
    }
    if (searchForm.categoryId) {
      params.categoryId = searchForm.categoryId
    }

    const res = await getBookList(params)
    if (res.code === 200) {
      books.value = res.data.records || []
      pagination.total = res.data.total || 0
    }
  } catch (error) {
    console.error('加载图书列表失败:', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.pageNum = 1
  loadBooks()
}

const loadReviews = async () => {
  if (!currentBook.value) return
  reviewsLoading.value = true
  try {
    const res = await getBookReviews(currentBook.value.id, reviewSortBy.value)
    if (res.code === 200) {
      reviews.value = res.data || []
    }
  } catch (error) {
    console.error('加载评论失败:', error)
  } finally {
    reviewsLoading.value = false
  }
}

const loadRatingStats = async () => {
  if (!currentBook.value) return
  try {
    const res = await getBookRatingStats(currentBook.value.id)
    if (res.code === 200) {
      ratingStats.value = res.data
    }
  } catch (error) {
    console.error('加载评分统计失败:', error)
  }
}

const checkUserCanReview = async () => {
  if (!currentBook.value || !isLoggedIn.value) {
    canReview.value = false
    hasPendingReview.value = false
    canReviewChecked.value = true
    return
  }
  try {
    const res = await checkCanReviewApi(currentBook.value.id)
    if (res.code === 200) {
      canReview.value = true
      hasPendingReview.value = false
    } else if (res.message === '您已提交评论，等待审核中') {
      canReview.value = false
      hasPendingReview.value = true
    } else {
      canReview.value = false
      hasPendingReview.value = false
    }
    canReviewChecked.value = true
  } catch (error) {
    canReview.value = false
    hasPendingReview.value = false
    canReviewChecked.value = true
  }
}

const handleViewDetail = async (row) => {
  try {
    const res = await getBookById(row.id)
    if (res.code === 200) {
      currentBook.value = res.data
      detailVisible.value = true
      reviews.value = []
      ratingStats.value = null
      canReview.value = false
      canReviewChecked.value = false
      reviewSortBy.value = 'createTime'
      
      await Promise.all([
        loadReviews(),
        loadRatingStats(),
        checkUserCanReview()
      ])
    }
  } catch (error) {
    console.error('获取图书详情失败:', error)
  }
}

const openReviewForm = () => {
  reviewForm.rating = null
  reviewForm.comment = ''
  reviewFormVisible.value = true
}

const submitReview = async () => {
  if (!currentBook.value) return
  
  if (!reviewForm.rating || reviewForm.rating < 1 || reviewForm.rating > 5) {
    ElMessage.warning('请选择1-5星评分')
    return
  }
  
  submitting.value = true
  try {
    const res = await submitReviewApi({
      bookId: currentBook.value.id,
      rating: reviewForm.rating,
      comment: reviewForm.comment
    })
    if (res.code === 200) {
      ElMessage.success('已提交，等待审核')
      reviewFormVisible.value = false
      hasPendingReview.value = true
      canReview.value = false
    } else {
      ElMessage.error(res.message || '提交失败')
    }
  } catch (error) {
    console.error('提交评论失败:', error)
    ElMessage.error('提交失败')
  } finally {
    submitting.value = false
  }
}

const handleBorrow = async (row) => {
  try {
    const checkRes = await checkCanBorrow(row.id)
    if (checkRes.code !== 200) {
      ElMessage.warning(checkRes.message)
      return
    }

    await ElMessageBox.confirm(
      `确定要借阅《${row.title}》吗？借阅期限为 30 天。`,
      '确认借阅',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      }
    )

    const res = await borrowBook(row.id)
    if (res.code === 200) {
      ElMessage.success('借阅成功！')
      loadBooks()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('借阅失败:', error)
    }
  }
}

const handleReserve = async (row) => {
  try {
    const checkRes = await checkCanReserve(row.id)
    if (checkRes.code !== 200) {
      ElMessage.warning(checkRes.message)
      return
    }

    await ElMessageBox.confirm(
      `确定要预约《${row.title}》吗？当前库存为0，预约后将加入等待队列。`,
      '确认预约',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      }
    )

    const res = await reserveBook(row.id)
    if (res.code === 200) {
      ElMessage.success('预约成功！图书有货后会通知您。')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('预约失败:', error)
    }
  }
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleDateString('zh-CN')
}

onMounted(() => {
  loadCategories()
  loadBooks()
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.search-box {
  display: flex;
  align-items: center;
}

.rating-summary {
  margin-top: 20px;
  padding: 15px;
  background-color: #f5f7fa;
  border-radius: 8px;
}

.rating-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.rating-label {
  font-weight: 500;
  color: #606266;
}

.review-count {
  color: #909399;
  font-size: 14px;
}

.divider-title {
  font-weight: 600;
  color: #303133;
}

.review-section {
  margin-top: 10px;
}

.review-sort {
  margin-bottom: 15px;
}

.review-list {
  max-height: 300px;
  overflow-y: auto;
}

.review-item {
  padding: 15px 0;
  border-bottom: 1px solid #ebeef5;
}

.review-item:last-child {
  border-bottom: none;
}

.review-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.review-user {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-avatar {
  background-color: #409eff;
  color: white;
}

.user-name {
  font-weight: 500;
  color: #303133;
}

.review-rating-time {
  display: flex;
  align-items: center;
  gap: 10px;
}

.review-time {
  font-size: 12px;
  color: #909399;
}

.review-content {
  color: #606266;
  line-height: 1.6;
  padding-left: 42px;
}
</style>
