package com.example.server.service.impl;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.server.common.ResultCode;
import com.example.server.dto.TagAddDTO;
import com.example.server.dto.TagUpdateDTO;
import com.example.server.entity.Tag;
import com.example.server.exception.BusinessException;
import com.example.server.mapper.TagMapper;
import com.example.server.service.TagService;
import com.example.server.vo.TagVO;

@Service
public class TagServiceImpl implements TagService {

	private final TagMapper tagMapper;
    private final JdbcTemplate jdbcTemplate;
    private final AtomicBoolean schemaInitialized = new AtomicBoolean(false);

	public TagServiceImpl(TagMapper tagMapper, JdbcTemplate jdbcTemplate) {
		this.tagMapper = tagMapper;
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public List<TagVO> listAll() {
		ensureTagTableReady();
		return tagMapper.selectList(new LambdaQueryWrapper<Tag>()
			.orderByAsc(Tag::getSortNo, Tag::getId))
			.stream()
			.map(this::toVO)
			.toList();
	}

	@Override
	public List<TagVO> listEnabled() {
		ensureTagTableReady();
		return tagMapper.selectList(new LambdaQueryWrapper<Tag>()
			.eq(Tag::getStatus, 1)
			.orderByAsc(Tag::getSortNo, Tag::getId))
			.stream()
			.map(this::toVO)
			.toList();
	}

	@Override
	@Transactional
	public void create(TagAddDTO tagAddDTO) {
		ensureTagTableReady();
		ensureNameUnique(tagAddDTO.getName(), null);
		Tag tag = new Tag();
		tag.setName(tagAddDTO.getName());
		tag.setSortNo(tagAddDTO.getSortNo());
		tag.setStatus(tagAddDTO.getStatus());
		tagMapper.insert(tag);
	}

	@Override
	@Transactional
	public void update(Long id, TagUpdateDTO tagUpdateDTO) {
		ensureTagTableReady();
		Tag tag = requireTag(id);
		ensureNameUnique(tagUpdateDTO.getName(), id);
		tag.setName(tagUpdateDTO.getName());
		tag.setSortNo(tagUpdateDTO.getSortNo());
		tag.setStatus(tagUpdateDTO.getStatus());
		tagMapper.updateById(tag);
	}

	@Override
	@Transactional
	public void updateStatus(Long id, Integer status) {
		ensureTagTableReady();
		Tag tag = requireTag(id);
		tag.setStatus(status);
		tagMapper.updateById(tag);
	}

	@Override
	@Transactional
	public void delete(Long id) {
		ensureTagTableReady();
		requireTag(id);
		tagMapper.deleteById(id);
	}

	private void ensureTagTableReady() {
		if (schemaInitialized.get()) {
			return;
		}
		synchronized (schemaInitialized) {
			if (schemaInitialized.get()) {
				return;
			}
			try {
				jdbcTemplate.execute("""
					CREATE TABLE IF NOT EXISTS article_tags (
						id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
						name VARCHAR(64) NOT NULL COMMENT 'Tag name',
						sort_no INT NOT NULL DEFAULT 0 COMMENT 'Sort order',
						status TINYINT NOT NULL DEFAULT 1 COMMENT '1 enabled 0 disabled',
						create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
						update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
						deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'Logical delete flag',
						PRIMARY KEY (id),
						UNIQUE KEY uk_article_tags_name (name)
					) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='News tag table'
				""");

				jdbcTemplate.batchUpdate(
					"INSERT IGNORE INTO article_tags(name, sort_no, status, deleted) VALUES (?, ?, 1, 0)",
					List.of(
						new Object[] { "全英公开赛", 1 },
						new Object[] { "石宇奇", 2 },
						new Object[] { "国羽", 3 },
						new Object[] { "男单", 4 },
						new Object[] { "女单", 5 },
						new Object[] { "男双", 6 },
						new Object[] { "女双", 7 },
						new Object[] { "混双", 8 },
						new Object[] { "训练技巧", 9 },
						new Object[] { "装备评测", 10 }
					));
				schemaInitialized.set(true);
			} catch (DataAccessException ex) {
				throw new BusinessException(ResultCode.SERVER_ERROR, "标签表初始化失败: " + ex.getMostSpecificCause().getMessage());
			}
		}
	}

	private Tag requireTag(Long id) {
		Tag tag = tagMapper.selectById(id);
		if (tag == null) {
			throw new BusinessException(ResultCode.NOT_FOUND, "tag not found");
		}
		return tag;
	}

	private void ensureNameUnique(String name, Long excludeId) {
		LambdaQueryWrapper<Tag> wrapper = new LambdaQueryWrapper<Tag>()
			.eq(Tag::getName, name);
		if (excludeId != null) {
			wrapper.ne(Tag::getId, excludeId);
		}
		if (tagMapper.selectCount(wrapper) > 0) {
			throw new BusinessException(ResultCode.BAD_REQUEST, "标签名称已存在");
		}
	}

	private TagVO toVO(Tag tag) {
		return TagVO.builder()
			.id(tag.getId())
			.name(tag.getName())
			.sortNo(tag.getSortNo())
			.status(tag.getStatus())
			.build();
	}
}
