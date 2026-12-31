import { AimOutlined } from '@ant-design/icons'
import { App, Button, Flex, Typography } from 'antd'
import type { LeafletEvent, Marker as LeafletMarker } from 'leaflet'
import { useEffect } from 'react'
import { MapContainer, Marker, TileLayer, useMap, useMapEvents } from 'react-leaflet'
import { env } from '@/config/env'
import './leafletIcon'

export interface LatLng {
  lat: number
  lng: number
}

interface LocationPickerProps {
  value?: LatLng
  onChange?: (value: LatLng) => void
}

const round6 = (n: number) => Math.round(n * 1e6) / 1e6

/** Chọn tọa độ khu trọ: nhấp lên bản đồ, kéo marker, hoặc lấy vị trí hiện tại của trình duyệt (FL-01) */
export function LocationPicker({ value, onChange }: LocationPickerProps) {
  const { message } = App.useApp()
  const set = (lat: number, lng: number) => onChange?.({ lat: round6(lat), lng: round6(lng) })
  const center: [number, number] = value ? [value.lat, value.lng] : env.mapDefaultCenter

  const useMyLocation = () => {
    if (!navigator.geolocation) {
      message.warning('Trình duyệt không hỗ trợ lấy vị trí')
      return
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => set(pos.coords.latitude, pos.coords.longitude),
      () => message.warning('Không lấy được vị trí, hãy cho phép trình duyệt truy cập vị trí hoặc chọn trên bản đồ'),
      { enableHighAccuracy: true, timeout: 10_000 },
    )
  }

  return (
    <Flex vertical gap={8}>
      <MapContainer center={center} zoom={value ? 16 : 13} className="location-picker" scrollWheelZoom>
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        />
        <FixSizeInDrawer />
        <FollowValue value={value} />
        <ClickToPick onPick={set} />
        {value && (
          <Marker
            position={[value.lat, value.lng]}
            draggable
            eventHandlers={{
              dragend: (e: LeafletEvent) => {
                const ll = (e.target as LeafletMarker).getLatLng()
                set(ll.lat, ll.lng)
              },
            }}
          />
        )}
      </MapContainer>
      <Flex justify="space-between" align="center" wrap gap={8}>
        <Typography.Text type="secondary">
          {value ? `Vĩ độ ${value.lat}, kinh độ ${value.lng}` : 'Nhấp lên bản đồ để đặt vị trí khu trọ, kéo ghim để chỉnh'}
        </Typography.Text>
        <Button size="small" icon={<AimOutlined />} onClick={useMyLocation}>
          Vị trí hiện tại
        </Button>
      </Flex>
    </Flex>
  )
}

/** Bản đồ mở trong Drawer có kích thước 0 lúc khởi tạo: tính lại kích thước sau khi Drawer mở xong */
function FixSizeInDrawer() {
  const map = useMap()
  useEffect(() => {
    const timer = setTimeout(() => map.invalidateSize(), 300)
    return () => clearTimeout(timer)
  }, [map])
  return null
}

function FollowValue({ value }: { value?: LatLng }) {
  const map = useMap()
  useEffect(() => {
    if (value) map.panTo([value.lat, value.lng])
  }, [map, value])
  return null
}

function ClickToPick({ onPick }: { onPick: (lat: number, lng: number) => void }) {
  useMapEvents({ click: (e) => onPick(e.latlng.lat, e.latlng.lng) })
  return null
}