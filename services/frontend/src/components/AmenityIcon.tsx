import { amenityIcons, fallbackAmenityIcon } from '@/utils/amenityIcons'

/** Biểu tượng của một tiện ích theo khóa icon lưu ở house-service */
export function AmenityIcon({ icon }: { icon: string }) {
  const { emoji, label } = amenityIcons[icon] ?? fallbackAmenityIcon
  return (
    <span role="img" aria-label={label} title={icon} style={{ fontSize: 18, lineHeight: 1 }}>
      {emoji}
    </span>
  )
}