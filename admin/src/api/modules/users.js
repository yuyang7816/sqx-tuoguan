export {
  createUserCenterApi as createUserApi,
  deleteUserCenterApi as deleteUserApi,
  getUserCenterDetail as getUserInfo,
  getUserCenterPage as getUserPage,
  updateUserCenterApi as updateUserApi,
} from '@/api/modules/user-center'

export async function toggleUserApi(id) {
  const { toggleUserStatusApi } = await import('@/api/modules/user-center')
  return toggleUserStatusApi(id)
}
