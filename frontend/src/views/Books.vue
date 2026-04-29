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
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="handleViewDetail(row)">
              详情
            </el-button>
            <el-button
              type="success"
              size="small"
              :disabled="row.availableQuantity <= 0"
              @click="handleBorrow(row)"
            >
              借阅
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
      width="600px"
    >
      <el-descriptions :column="2" border v-if="currentBook">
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
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button
          type="success"
          :disabled="!currentBook || currentBook.availableQuantity <= 0"
          @click="handleBorrow(currentBook); detailVisible = false"
        >
          借阅此书
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getBookList, getBookById } from '@/api/book'
import { getAllCategories } from '@/api/category'
import { borrowBook, checkCanBorrow } from '@/api/borrow'

const loading = ref(false)
const books = ref([])
const categories = ref([])
const detailVisible = ref(false)
const currentBook = ref(null)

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

const handleViewDetail = async (row) => {
  try {
    const res = await getBookById(row.id)
    if (res.code === 200) {
      currentBook.value = res.data
      detailVisible.value = true
    }
  } catch (error) {
    console.error('获取图书详情失败:', error)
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
</style>
