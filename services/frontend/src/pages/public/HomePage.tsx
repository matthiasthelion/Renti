import { useQuery } from '@tanstack/react-query'
import { Alert, Card, Col, Empty, Flex, InputNumber, Row, Slider, Spin, Typography } from 'antd'
import { useState } from 'react'
import { Link } from 'react-router'
import { getErrorMessage } from '@/api/http'
import { roomApi } from '@/api/roomApi'
import { RoomMap } from '@/components/map/RoomMap'
import { env } from '@/config/env'
import { formatVnd } from '@/utils/format'

/** Trang chủ: tìm phòng theo bán kính trên bản đồ (FT-01 → FT-03) */
export default function HomePage() {
  const [center, setCenter] = useState<[number, number]>(env.mapDefaultCenter)
  const [radiusKm, setRadiusKm] = useState(env.mapDefaultRadiusKm)
  const [minPrice, setMinPrice] = useState<number | null>(null)
  const [maxPrice, setMaxPrice] = useState<number | null>(null)

  const {
    data: rooms = [],
    isFetching,
    error,
  } = useQuery({
    queryKey: ['rooms', 'nearby', center, radiusKm, minPrice, maxPrice],
    queryFn: () =>
      roomApi.nearby({
        lat: center[0],
        lng: center[1],
        radiusKm,
        minPrice: minPrice ?? undefined,
        maxPrice: maxPrice ?? undefined,
      }),
  })

  return (
    <Flex vertical gap={16}>
      <Typography.Title level={3} style={{ margin: 0 }}>
        Tìm phòng trọ quanh bạn
      </Typography.Title>

      <Card size="small">
        <Row gutter={[16, 8]} align="middle">
          <Col xs={24} md={10}>
            <Typography.Text>Bán kính: {radiusKm} km</Typography.Text>
            <Slider min={1} max={10} value={radiusKm} onChange={setRadiusKm} />
          </Col>
          <Col xs={12} md={7}>
            <InputNumber
              style={{ width: '100%' }}
              placeholder="Giá từ (đ)"
              min={0}
              step={500000}
              value={minPrice}
              onChange={setMinPrice}
            />
          </Col>
          <Col xs={12} md={7}>
            <InputNumber
              style={{ width: '100%' }}
              placeholder="Giá đến (đ)"
              min={0}
              step={500000}
              value={maxPrice}
              onChange={setMaxPrice}
            />
          </Col>
        </Row>
        <Typography.Text type="secondary">Nhấp lên bản đồ để đổi tâm tìm kiếm.</Typography.Text>
      </Card>

      {error && (
        <Alert type="warning" showIcon title="Chưa tải được danh sách phòng" description={getErrorMessage(error)} />
      )}

      <Row gutter={16}>
        <Col xs={24} lg={15}>
          <RoomMap center={center} radiusKm={radiusKm} rooms={rooms} onPickCenter={setCenter} />
        </Col>
        <Col xs={24} lg={9}>
          <Spin spinning={isFetching}>
            <Flex vertical gap={12} style={{ maxHeight: 520, overflowY: 'auto' }}>
              {rooms.length === 0 && <Empty description="Không có phòng nào trong bán kính này" />}
              {rooms.map((room) => (
                <Link key={room.id} to={`/rooms/${room.id}`}>
                  <Card size="small" hoverable>
                    <Typography.Text strong>{room.title}</Typography.Text>
                    <br />
                    <Typography.Text type="danger">{formatVnd(room.price)}</Typography.Text> / tháng · {room.areaM2} m²
                    <br />
                    <Typography.Text type="secondary">
                      {room.address}
                      {room.distanceKm != null && ` · ${room.distanceKm.toFixed(1)} km`}
                    </Typography.Text>
                  </Card>
                </Link>
              ))}
            </Flex>
          </Spin>
        </Col>
      </Row>
    </Flex>
  )
}
