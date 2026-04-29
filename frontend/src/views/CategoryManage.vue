<template>
  <div class="category-manage-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>分类管理</span>
          <el-button type="primary" @click="handleAdd">
            <el-icon><Plus /></el-icon>
            新增分类
          </el-button>
        </div>
      </template>

      <el-table
        :data="categoryTree"
        v-loading="loading"
        row-key="id"
        :tree-props="{ children: 'children' }"
        stripe
        default-expand-all
        style="width: 100%"
      >
        <el-table-column prop="name" label="分类名称" min-width="250">
          <template #default="{ row }">
            <span :style="{ paddingLeft: (getLevel(row) * 20) + 'px' }">
              <el-icon v-if="row.children && row.children.length > 0">
                <Folder />
              </el-icon>
              <el-icon v-else>
                <Document />
              </el-icon>
              <span style="margin-left: 8px">{{ row.name }}</span>
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="300" />
        <el-table-column prop="sortOrder" label="排序" width="100" align="center" />
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="handleEdit(row)">
              编辑
            </el-button>
            <el-button type="danger" size="small" @click="handleDelete(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑分类' : '新增分类'"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="80px"
      >
        <el-form-item label="分类名" prop="name">
          <el-input v-model="form.name" placeholder="请输入分类名称" />
        </el-form-item>
        <el-form-item label="父分类" prop="parentId">
          <el-tree-select
            v-model="form.parentId"
            :data="selectTreeData"
            :props="{ label: 'name', value: 'id', children: 'children' }"
            placeholder="请选择父分类（不选则为顶级分类）"
            check-strictly
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="排序" prop="sortOrder">
          <el-input-number
            v-model="form.sortOrder"
            :min="0"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            placeholder="请输入分类描述"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAllCategories, getCategoryTree, addCategory, updateCategory, deleteCategory } from '@/api/category'

const loading = ref(false)
const submitLoading = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref(null)
const categoryTree = ref([])
const categories = ref([])

const form = reactive({
  id: null,
  name: '',
  parentId: null,
  sortOrder: 0,
  description: ''
})

const selectTreeData = computed(() => {
  const result = [
    {
      id: 0,
      name: '顶级分类',
      children: categoryTree.value || []
    }
  ]
  return result
})

const rules = {
  name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }]
}

const getLevel = (row) => {
  let level = 0
  const findLevel = (items, target, currentLevel) => {
    for (const item of items) {
      if (item.id === target.id) {
        level = currentLevel
        return true
      }
      if (item.children && item.children.length > 0) {
        if (findLevel(item.children, target, currentLevel + 1)) {
          return true
        }
      }
    }
    return false
  }
  findLevel(categoryTree.value, row, 0)
  return level
}

const loadCategories = async () => {
  loading.value = true
  try {
    const [listRes, treeRes] = await Promise.all([
      getAllCategories(),
      getCategoryTree()
    ])
    
    if (listRes.code === 200) {
      categories.value = listRes.data || []
    }
    if (treeRes.code === 200) {
      categoryTree.value = treeRes.data || []
    }
  } catch (error) {
    console.error('加载分类失败:', error)
  } finally {
    loading.value = false
  }
}

const resetForm = () => {
  form.id = null
  form.name = ''
  form.parentId = null
  form.sortOrder = 0
  form.description = ''
}

const handleAdd = () => {
  isEdit.value = false
  resetForm()
  dialogVisible.value = true
}

const handleEdit = (row) => {
  isEdit.value = true
  form.id = row.id
  form.name = row.name
  form.parentId = row.parentId === 0 ? null : row.parentId
  form.sortOrder = row.sortOrder || 0
  form.description = row.description || ''
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true
      try {
        const data = { ...form }
        if (data.parentId === null) {
          data.parentId = 0
        }
        
        let res
        if (isEdit.value) {
          res = await updateCategory(data)
        } else {
          res = await addCategory(data)
        }
        
        if (res.code === 200) {
          ElMessage.success(isEdit.value ? '更新成功' : '添加成功')
          dialogVisible.value = false
          loadCategories()
        }
      } catch (error) {
        console.error('提交失败:', error)
      } finally {
        submitLoading.value = false
      }
    }
  })
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除分类「${row.name}」吗？如果分类下有图书或子分类将无法删除。`,
      '警告',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    const res = await deleteCategory(row.id)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      loadCategories()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
    }
  }
}

onMounted(() => {
  loadCategories()
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

:deep(.el-table__expand-icon) {
  margin-right: 8px;
}
</style>
