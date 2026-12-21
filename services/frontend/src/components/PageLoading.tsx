import { Flex, Spin } from 'antd'

/** Hiện trong lúc tải code của một trang (route lazy) */
export function PageLoading() {
  return (
    <Flex justify="center" align="center" style={{ minHeight: 320 }}>
      <Spin size="large" />
    </Flex>
  )
}
