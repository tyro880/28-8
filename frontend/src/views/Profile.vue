<template>
  <div class="profile-container">
    <el-row :gutter="20">
      <el-col :span="8">
        <el-card>
          <template #header>
            <span>个人信息</span>
          </template>
          <div class="user-info-card">
            <el-avatar :size="100" class="user-avatar">
              <el-icon :size="60"><UserFilled /></el-icon>
            </el-avatar>
            <div class="user-basic">
              <h3>{{ userInfo.name || userInfo.username }}</h3>
              <el-tag :type="userInfo.role === 'admin' ? 'danger' : 'success'">
                {{ userInfo.role === 'admin' ? '管理员' : '读者' }}
              </el-tag>
            </div>
            <el-divider />
            <el-descriptions :column="1" border>
              <el-descriptions-item label="用户名">
                {{ userInfo.username }}
              </el-descriptions-item>
              <el-descriptions-item label="邮箱">
                {{ userInfo.email || '-' }}
              </el-descriptions-item>
              <el-descriptions-item label="手机号">
                {{ userInfo.phone || '-' }}
              </el-descriptions-item>
            </el-descriptions>
          </div>
        </el-card>

        <el-card style="margin-top: 20px">
          <template #header>
            <span>借阅统计</span>
          </template>
          <el-row :gutter="20">
            <el-col :span="12">
              <div class="stat-item">
                <div class="stat-value">{{ borrowStats.borrowed }}</div>
                <div class="stat-label">借阅中</div>
              </div>
            </el-col>
            <el-col :span="12">
              <div class="stat-item">
                <div class="stat-value">{{ borrowStats.returned }}</div>
                <div class="stat-label">已归还</div>
              </div>
            </el-col>
          </el-row>
        </el-card>
      </el-col>

      <el-col :span="16">
        <el-card>
          <template #header>
            <span>编辑资料</span>
          </template>
          <el-form
            ref="formRef"
            :model="form"
            :rules="rules"
            label-width="100px"
            style="max-width: 500px"
          >
            <el-form-item label="用户名">
              <el-input :value="userInfo.username" disabled />
            </el-form-item>
            <el-form-item label="姓名" prop="name">
              <el-input v-model="form.name" placeholder="请输入真实姓名" />
            </el-form-item>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="form.email" placeholder="请输入邮箱" />
            </el-form-item>
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="form.phone" placeholder="请输入手机号" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="submitLoading" @click="handleSubmit">
                保存修改
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>

        <el-card style="margin-top: 20px">
          <template #header>
            <span>修改密码</span>
          </template>
          <el-form
            ref="pwdFormRef"
            :model="pwdForm"
            :rules="pwdRules"
            label-width="120px"
            style="max-width: 500px"
          >
            <el-form-item label="新密码" prop="newPassword">
              <el-input
                v-model="pwdForm.newPassword"
                type="password"
                placeholder="请输入新密码"
                show-password
              />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input
                v-model="pwdForm.confirmPassword"
                type="password"
                placeholder="请确认新密码"
                show-password
              />
            </el-form-item>
            <el-form-item>
              <el-button type="warning" :loading="pwdSubmitLoading" @click="handleChangePwd">
                修改密码
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'
import { updateUser, resetPassword } from '@/api/user'
import { getMyBorrowRecords } from '@/api/borrow'

const userStore = useUserStore()
const userInfo = computed(() => userStore.userInfo)

const formRef = ref(null)
const pwdFormRef = ref(null)
const submitLoading = ref(false)
const pwdSubmitLoading = ref(false)

const borrowStats = reactive({
  borrowed: 0,
  returned: 0
})

const form = reactive({
  name: '',
  email: '',
  phone: ''
})

const pwdForm = reactive({
  newPassword: '',
  confirmPassword: ''
})

const rules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  email: [
    { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
  ],
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ]
}

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== pwdForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const pwdRules = {
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为 6-20 个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

const loadBorrowStats = async () => {
  try {
    const res = await getMyBorrowRecords()
    if (res.code === 200) {
      const records = res.data || []
      borrowStats.borrowed = records.filter(r => r.status === 'borrowed' || r.status === 'overdue').length
      borrowStats.returned = records.filter(r => r.status === 'returned').length
    }
  } catch (error) {
    console.error('加载借阅统计失败:', error)
  }
}

const initForm = () => {
  form.name = userInfo.value.name || ''
  form.email = userInfo.value.email || ''
  form.phone = userInfo.value.phone || ''
}

const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true
      try {
        const data = {
          id: userInfo.value.userId,
          name: form.name,
          email: form.email,
          phone: form.phone
        }
        
        const res = await updateUser(data)
        if (res.code === 200) {
          ElMessage.success('修改成功')
          userStore.setUserInfo({
            ...userStore.userInfo,
            name: form.name,
            email: form.email,
            phone: form.phone
          })
        }
      } catch (error) {
        console.error('更新失败:', error)
      } finally {
        submitLoading.value = false
      }
    }
  })
}

const handleChangePwd = async () => {
  if (!pwdFormRef.value) return
  
  await pwdFormRef.value.validate(async (valid) => {
    if (valid) {
      try {
        await ElMessageBox.confirm(
          '确定要修改密码吗？修改后需要重新登录。',
          '提示',
          {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: 'warning'
          }
        )

        pwdSubmitLoading.value = true
        const res = await resetPassword(userInfo.value.userId, pwdForm.newPassword)
        if (res.code === 200) {
          ElMessage.success('密码修改成功，请重新登录')
          userStore.logout()
          window.location.href = '/login'
        }
      } catch (error) {
        if (error !== 'cancel') {
          console.error('修改密码失败:', error)
        }
      } finally {
        pwdSubmitLoading.value = false
      }
    }
  })
}

onMounted(() => {
  initForm()
  loadBorrowStats()
})
</script>

<style scoped>
.user-info-card {
  text-align: center;
}

.user-avatar {
  background-color: #409eff;
  color: #fff;
  margin-bottom: 15px;
}

.user-basic h3 {
  margin-bottom: 10px;
  font-size: 20px;
  color: #303133;
}

.stat-item {
  text-align: center;
  padding: 10px;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #409eff;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-top: 5px;
}
</style>
