package com.example.kottabi.controller;

/** Upper bound for the {@code size} query parameter of list endpoints (each page/size is cached separately). */
public final class PageLimits {

	/** The frontend's select options load up to 1000 rows (hooks/useOptions.js). */
	public static final int MAX_SIZE = 1000;

	private PageLimits() {}
}
