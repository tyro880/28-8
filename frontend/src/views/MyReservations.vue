<template>
  <div class="my-reservations-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>我的预约</span>
        </div>
      </template>

      <el-empty v-if="reservations.length === 0 && !loading" description="暂无预约记录">
        <el-button type="primary" @click="goToBooks">
          去图书列表
        </el-button>
      </el-empty>

      <el-table :data="reservations" v-loading="loading" stripe v-else>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="bookTitle" label="书名" min-width="200" />
        <el-table-column prop="bookAuthor" label="作者" width="100" />
        <el-table-column label="排队状态" width="120">
          <template #default="{ row }">
            <el-tag :type="getQueueStatusType(row.status)" size="small">
              {{ getQueueStatusText(row) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="排队位置" width="100" align="center">
          <template #default="{ row }">
            <span v-if="row.status === 'reserved'" class="queue-position">
              第 {{ row.queuePosition }} 位
            </span>
            <span v-else-if="row.status === 'available'" class="available-notice">
              <el-icon><Bell /></el-icon>
              可借阅
            </span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="预约时间" width="160">
          <template #default="{ row }">
            {{ formatDateTime(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column prop="notifyTime" label="通知时间" width="160">
          <template #default="{ row }">
            {{ row.notifyTime ? formatDateTime(row.notifyTime) : '-' }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'available'"
              type="success"
              size="small"
              @click="handleBorrowReserved(row)"
            >
              借阅
            </el-button>
            <el-button
              v-if="row.status === 'reserved' || row.status === 'available'"
              type="danger"
              size="small"
              @click="handleCancelReservation(row)"
            >
              取消预约
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyReservations, cancelReservation, borrowReservedBook } from '@/api/borrow'

const router = useRouter()

const loading = ref(false)
const reservations = ref([])

const loadReservations = async () => {
  loading.value = true
  try {
    const res = await getMyReservations()
    if (res.code === 200) {
      reservations.value = res.data || []
    }
  } catch (error) {
    console.error('加载预约记录失败:', error)
  } finally {
    loading.value = false
  }
}

const getQueueStatusType = (status) => {
  const types = {
    reserved: 'warning',
    available: 'success',
    borrowed: 'primary',
    returned: 'success'
  }
  return types[status] || 'info'
}

const getQueueStatusText = (row) => {
  if (row.status === 'reserved') {
    return '排队中'
  } else if (row.status === 'available') {
    return '可借阅'
  } else if (row.status === 'borrowed') {
    return '已借阅'
  } else if (row.status === 'returned') {
    return '已归还'
  }
  return row.status
}

const formatDateTime = (dateTime) => {
  if (!dateTime) return ''
  const date = new Date(dateTime)
  return date.toLocaleString('zh-CN')
}

const goToBooks = () => {
  router.push('/books')
}

const handleBorrowReserved = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要借阅《${row.bookTitle}》吗？这是您预约的图书。`,
      '确认借阅',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      }
    )

    const res = await borrowReservedBook(row.id)
    if (res.code === 200) {
      ElMessage.success('借阅成功！')
      loadReservations()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('借阅失败:', error)
    }
  }
}

const handleCancelReservation = async (row) => {
  try {
    let confirmMsg = `确定要取消《${row.bookTitle}》的预约吗？`
    if (row.status === 'available') {
      confirmMsg = `确定要取消《${row.bookTitle}》的预约吗？该书已到货，取消后需重新预约。`
    }

    await ElMessageBox.confirm(confirmMsg, '确认取消', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const res = await cancelReservation(row.id)
    if (res.code === 200) {
      ElMessage.success('取消预约成功！')
      loadReservations()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('取消预约失败:', error)
    }
  }
}

onMounted(() => {
  loadReservations()
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.queue-position {
  color: #e6a23c;
  font-weight: 500;
}

.available-notice {
  color: #67c23a;
  font-weight: 500;
  display: flex;
  align-items: center;
  gap: 4px;
}
</style>
