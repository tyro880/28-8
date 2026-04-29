<template>
  <div class="borrow-manage-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>借阅管理</span>
          <el-radio-group v-model="activeTab" @change="handleTabChange">
            <el-radio-button label="my">我的借阅</el-radio-button>
            <el-radio-button label="all" v-if="isAdmin">全部记录</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="状态" v-if="activeTab === 'all'">
          <el-select v-model="searchForm.status" placeholder="全部状态" clearable style="width: 120px">
            <el-option label="借阅中" value="borrowed" />
            <el-option label="已归还" value="returned" />
            <el-option label="已逾期" value="overdue" />
          </el-select>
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

      <el-table :data="records" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="bookTitle" label="书名" min-width="180" />
        <el-table-column prop="bookAuthor" label="作者" width="100" />
        <el-table-column prop="username" label="借阅人" width="100" v-if="activeTab === 'all'" />
        <el-table-column prop="borrowDate" label="借阅日期" width="110" />
        <el-table-column prop="dueDate" label="应还日期" width="110" />
        <el-table-column prop="returnDate" label="实际还书" width="110">
          <template #default="{ row }">
            {{ row.returnDate || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="fineAmount" label="罚款" width="100">
          <template #default="{ row }">
            <span v-if="row.fineAmount && row.fineAmount > 0" style="color: #f56c6c">
              ¥{{ row.fineAmount }}
            </span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button
              type="success"
              size="small"
              v-if="row.status === 'borrowed' || row.status === 'overdue'"
              @click="handleReturn(row)"
            >
              还书
            </el-button>
            <el-button type="primary" size="small" @click="handleViewDetail(row)">
              详情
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
        @size-change="loadRecords"
        @current-change="loadRecords"
      />
    </el-card>

    <el-dialog
      v-model="detailVisible"
      title="借阅详情"
      width="500px"
    >
      <el-descriptions :column="1" border v-if="currentRecord">
        <el-descriptions-item label="书名">{{ currentRecord.bookTitle }}</el-descriptions-item>
        <el-descriptions-item label="作者">{{ currentRecord.bookAuthor }}</el-descriptions-item>
        <el-descriptions-item label="借阅人">{{ currentRecord.userName || currentRecord.username }}</el-descriptions-item>
        <el-descriptions-item label="借阅日期">{{ currentRecord.borrowDate }}</el-descriptions-item>
        <el-descriptions-item label="应还日期">{{ currentRecord.dueDate }}</el-descriptions-item>
        <el-descriptions-item label="实际还书">
          {{ currentRecord.returnDate || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="getStatusType(currentRecord.status)" size="small">
            {{ getStatusText(currentRecord.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="罚款金额">
          <span v-if="currentRecord.fineAmount && currentRecord.fineAmount > 0" style="color: #f56c6c">
            ¥{{ currentRecord.fineAmount }}
          </span>
          <span v-else>无</span>
        </el-descriptions-item>
        <el-descriptions-item label="备注">
          {{ currentRecord.remark || '无' }}
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'
import { getBorrowList, getMyBorrowRecords, getBorrowRecordById, returnBook } from '@/api/borrow'

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)

const loading = ref(false)
const activeTab = ref('my')
const detailVisible = ref(false)
const currentRecord = ref(null)
const records = ref([])

const searchForm = reactive({
  status: null
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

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

const loadRecords = async () => {
  loading.value = true
  try {
    let res
    if (activeTab.value === 'my') {
      res = await getMyBorrowRecords(searchForm.status)
      if (res.code === 200) {
        records.value = res.data || []
        pagination.total = res.data?.length || 0
      }
    } else {
      const params = {
        pageNum: pagination.pageNum,
        pageSize: pagination.pageSize
      }
      if (searchForm.status) {
        params.status = searchForm.status
      }
      res = await getBorrowList(params)
      if (res.code === 200) {
        records.value = res.data.records || []
        pagination.total = res.data.total || 0
      }
    }
  } catch (error) {
    console.error('加载借阅记录失败:', error)
  } finally {
    loading.value = false
  }
}

const handleTabChange = () => {
  pagination.pageNum = 1
  searchForm.status = null
  loadRecords()
}

const handleSearch = () => {
  pagination.pageNum = 1
  loadRecords()
}

const handleReset = () => {
  searchForm.status = null
  handleSearch()
}

const handleViewDetail = async (row) => {
  try {
    const res = await getBorrowRecordById(row.id)
    if (res.code === 200) {
      currentRecord.value = res.data
      detailVisible.value = true
    }
  } catch (error) {
    console.error('获取借阅详情失败:', error)
  }
}

const handleReturn = async (row) => {
  try {
    let confirmMsg = `确定要归还《${row.bookTitle}》吗？`
    if (row.status === 'overdue') {
      confirmMsg = `此书已逾期，确定要归还吗？`
    }

    await ElMessageBox.confirm(confirmMsg, '确认还书', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'info'
    })

    const res = await returnBook(row.id)
    if (res.code === 200) {
      if (res.data.fineAmount && res.data.fineAmount > 0) {
        ElMessage.warning(`还书成功！逾期罚款：¥${res.data.fineAmount}`)
      } else {
        ElMessage.success('还书成功！')
      }
      loadRecords()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('还书失败:', error)
    }
  }
}

onMounted(() => {
  loadRecords()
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
</style>
